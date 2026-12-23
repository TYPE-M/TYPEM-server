#!/usr/bin/env bash
# VM에서 실행하는 배포 스크립트. 배포 워크플로우가 ~/typem/next에 올리고 실행한다.
#
#   deploy.sh <이미지> [GHCR 사용자]   (GHCR 토큰은 표준 입력으로 받는다)
#
# 새 이미지로 바꾸고 health를 확인한다. 실패하면 마지막 정상 배포로 되돌리고 1로 끝난다.
# Actions 로그는 누구나 볼 수 있으므로 서버 로그는 출력하지 않고 VM의 failed.log에 남긴다.
set -Eeuo pipefail
umask 077

HEALTH_URL=http://127.0.0.1:8080/actuator/health
HEALTH_TIMEOUT=${HEALTH_TIMEOUT:-180}
export AI_IMAGE=${AI_IMAGE:-ghcr.io/type-m/typem-ai:latest}

# 마지막으로 health를 통과한 배포와 그 직전 배포
CURRENT=current
PREVIOUS=previous

log() { echo "[deploy] $*"; }

# compose <compose 파일> <이미지> <명령...>
compose() {
    local file=$1 image=$2
    shift 2
    SERVER_IMAGE=$image docker compose --project-directory . --env-file .env -f "$file" "$@"
}

pull_image() {
    if docker image inspect "$1" >/dev/null 2>&1; then
        log "이미 받은 이미지입니다."
        return
    fi
    pull "$@"
}

pull() {
    local image=$1 user=$2 token=$3
    # 로그인 정보가 VM에 남지 않도록 임시 폴더를 쓰고 지운다.
    local config status=0
    config=$(mktemp -d)
    if [[ -n $token ]]; then
        printf '%s' "$token" |
            DOCKER_CONFIG=$config docker login ghcr.io -u "$user" --password-stdin >/dev/null 2>&1 ||
            log "GHCR 로그인에 실패했습니다."
    fi
    DOCKER_CONFIG=$config docker pull --quiet "$image" || status=$?
    rm -rf "$config"
    return "$status"
}

wait_healthy() {
    local file=$1 image=$2 container restarts body deadline=$((SECONDS + HEALTH_TIMEOUT))
    container=$(compose "$file" "$image" ps -aq server)
    while ((SECONDS < deadline)); do
        body=$(curl -fsS --max-time 5 "$HEALTH_URL" 2>/dev/null || true)
        if [[ $body == *'"status":"UP"'* ]]; then
            return 0
        fi
        restarts=$(docker inspect -f '{{.RestartCount}}' "$container" 2>/dev/null || echo 0)
        if ((restarts >= 3)); then
            log "서버가 켜지지 못하고 계속 재시작됩니다."
            return 1
        fi
        sleep 3
    done
    log "${HEALTH_TIMEOUT}초 안에 health가 UP이 되지 않았습니다."
    return 1
}

start() {
    compose "$1" "$2" up -d --quiet-pull && wait_healthy "$1" "$2"
}

rollback() {
    local failed_image=$1
    compose next/docker-compose.prod.yml "$failed_image" logs --no-color --tail 500 >failed.log 2>&1 || true
    log "실패한 배포의 로그를 VM의 ~/typem/failed.log에 남겼습니다."

    if [[ ! -f $CURRENT/image ]]; then
        log "되돌릴 이전 배포가 없어 서버를 멈춥니다."
        compose next/docker-compose.prod.yml "$failed_image" stop server || true
        return
    fi
    local image
    image=$(<"$CURRENT/image")
    log "이전 이미지로 되돌립니다: $image"
    if start "$CURRENT/docker-compose.prod.yml" "$image"; then
        log "되돌리기를 마쳤습니다."
    else
        log "되돌리기도 실패했습니다. VM에 접속해 확인해 주세요."
    fi
}

record() {
    local image=$1
    # 같은 이미지를 다시 배포할 때는 되돌리기용 기록을 덮어쓰지 않는다.
    if [[ -f $CURRENT/image && $(<"$CURRENT/image") != "$image" ]]; then
        rm -rf "$PREVIOUS"
        mv "$CURRENT" "$PREVIOUS"
    fi
    mkdir -p "$CURRENT"
    cp next/docker-compose.prod.yml "$CURRENT/docker-compose.prod.yml"
    echo "$image" >"$CURRENT/image"
}

# 지금 이미지와 직전 이미지만 남기고 서버 이미지를 지운다.
clean_images() {
    local repository=${1%:*} image
    local keep
    keep=$(cat "$CURRENT/image" "$PREVIOUS/image" 2>/dev/null || true)
    while read -r image; do
        if [[ -n $image ]] && ! grep -qxF "$image" <<<"$keep"; then
            docker image rm "$image" >/dev/null 2>&1 && log "이미지 삭제: $image" || true
        fi
    done < <(docker image ls --format '{{.Repository}}:{{.Tag}}' "$repository")
}

# AI 서버를 켠다. 없어도 기본 문항으로 돌아가므로, 실패해도 배포를 실패로 처리하지 않는다.
start_ai() {
    local server_image=$1 user=$2 token=$3 name
    for name in AI_SERVER_KEY CLOUDFLARE_ACCOUNT_ID CLOUDFLARE_API_TOKEN CLOUDFLARE_MODEL; do
        if ! grep -qE "^$name=.+" .env; then
            log "AI 서버를 켜지 않습니다. .env에 $name이 없습니다."
            return
        fi
    done
    pull "$AI_IMAGE" "$user" "$token" >/dev/null 2>&1 ||
        log "AI 서버 이미지를 새로 받지 못했습니다. 이미 받은 이미지가 있으면 그것을 씁니다."
    if docker image inspect "$AI_IMAGE" >/dev/null 2>&1 &&
        compose next/docker-compose.prod.yml "$server_image" up -d ai >/dev/null 2>&1; then
        log "AI 서버를 켰습니다."
        docker image prune -f --filter label=org.opencontainers.image.source=https://github.com/TYPE-M/TYPEM-ai >/dev/null || true
    else
        log "AI 서버를 켜지 못했습니다. 기본 문항으로 동작합니다."
    fi
}

main() {
    local image=${1:?이미지를 입력해 주세요} user=${2:-} token=""
    if [[ -n $user ]]; then
        token=$(cat)
    fi

    cd "$(dirname "${BASH_SOURCE[0]}")/.."
    if [[ ! -f .env ]]; then
        log "VM의 typem 폴더에 .env가 없습니다. docs/deploy.md를 보고 만들어 주세요."
        return 1
    fi

    # SSH가 끊겨 다시 실행되어도 배포가 겹치지 않게 한다.
    exec 9>.lock
    flock -w 600 9 || { log "다른 배포가 끝나지 않았습니다."; return 1; }

    log "배포를 시작합니다: $image"
    if ! pull_image "$image" "$user" "$token"; then
        log "이미지를 받지 못했습니다. 실행 중인 서버는 그대로 둡니다."
        return 1
    fi

    if start next/docker-compose.prod.yml "$image"; then
        record "$image"
        clean_images "$image"
        start_ai "$image" "$user" "$token"
        log "배포를 마쳤습니다."
    else
        log "배포에 실패했습니다."
        rollback "$image"
        clean_images "$image"
        return 1
    fi
}

main "$@"
exit
