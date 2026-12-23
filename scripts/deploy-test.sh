#!/usr/bin/env bash
# deploy.sh와 docker-compose.prod.yml을 실제 Docker로 검사한다. CI에서 실행한다.
#
#   deploy-test.sh <검사할 서버 이미지>
set -Eeuo pipefail

image=${1:?이미지를 입력해 주세요}
repository=typem-deploy-test
root=$(cd "$(dirname "$0")/.." && pwd)
dir=$(mktemp -d)

cleanup() {
    SERVER_IMAGE=$image docker compose --env-file "$dir/.env" -f "$root/docker-compose.prod.yml" --profile ai down -v || true
}
trap cleanup EXIT

fail() {
    echo "::error::$*"
    cat "$dir/failed.log" 2>/dev/null || true
    exit 1
}
deploy() { HEALTH_TIMEOUT=120 bash "$dir/next/deploy.sh" "$1"; }
running() { docker inspect -f '{{.Config.Image}}' typem-server-1; }
healthy() { [[ $(curl -fsS http://127.0.0.1:8080/actuator/health) == *'"status":"UP"'* ]]; }
exists() { docker image inspect "$1" >/dev/null 2>&1; }

mkdir "$dir/next"
cp "$root/scripts/deploy.sh" "$root/docker-compose.prod.yml" "$dir/next/"
# 이 검사에서만 쓰고 버리는 값
cat >"$dir/.env" <<EOF
DB_NAME=typem
DB_USERNAME=typem
DB_PASSWORD=$(openssl rand -hex 16)
DB_ROOT_PASSWORD=$(openssl rand -hex 16)
JWT_SECRET=$(openssl rand -hex 32)
DATAGSM_CLIENT_ID=
DATAGSM_CLIENT_SECRET=
DATAGSM_REDIRECT_URI=
FRONTEND_URL=http://localhost:3000
EOF

# 검사용 이미지는 이름을 따로 써서, 이미지 정리가 원본 이미지를 지우지 않게 한다.
good() { docker tag "$image" "$repository:$1"; }
broken() {
    docker build -q -t "$repository:broken" - >/dev/null <<EOF
FROM $image
ENTRYPOINT ["false"]
EOF
}

echo "== 첫 배포가 실패하면 실패로 끝난다"
broken
if deploy "$repository:broken"; then fail "고장 난 이미지가 성공으로 처리됐습니다"; fi

echo "== 정상 이미지를 배포한다"
good v1
deploy "$repository:v1" || fail "v1 배포 실패"
healthy || fail "v1 health 실패"

echo "== MySQL 포트는 열려 있지 않고, 재부팅하면 다시 켜진다"
[[ -z $(docker port typem-mysql-1) ]] || fail "MySQL 포트가 열려 있습니다"
for container in typem-server-1 typem-mysql-1; do
    [[ $(docker inspect -f '{{.HostConfig.RestartPolicy.Name}}' "$container") == unless-stopped ]] ||
        fail "$container 자동 재시작 설정이 없습니다"
done

echo "== 고장 난 이미지를 배포하면 이전 이미지로 되돌린다"
broken
if deploy "$repository:broken"; then fail "고장 난 이미지가 성공으로 처리됐습니다"; fi
[[ $(running) == "$repository:v1" ]] || fail "v1으로 되돌아가지 않았습니다: $(running)"
healthy || fail "되돌린 뒤 health 실패"
if exists "$repository:broken"; then fail "실패한 이미지가 남아 있습니다"; fi

echo "== 되돌리기용 이미지만 남긴다"
good v2
deploy "$repository:v2" || fail "v2 배포 실패"
good v3
deploy "$repository:v3" || fail "v3 배포 실패"
exists "$repository:v3" || fail "실행 중인 이미지가 지워졌습니다"
exists "$repository:v2" || fail "되돌리기용 이미지가 지워졌습니다"
if exists "$repository:v1"; then fail "오래된 이미지가 남아 있습니다"; fi

echo "== AI 서버 설정이 없으면 켜지 않는다"
[[ -z $(docker ps -aq --filter name=typem-ai-1) ]] || fail "AI 서버가 켜졌습니다"

echo "== AI 서버 이미지를 받지 못해도 배포는 성공한다"
cat >>"$dir/.env" <<EOF
AI_SERVER_KEY=test
CLOUDFLARE_ACCOUNT_ID=test
CLOUDFLARE_API_TOKEN=test
CLOUDFLARE_MODEL=test
EOF
AI_IMAGE=$repository-ai:missing deploy "$repository:v3" || fail "AI 서버 때문에 배포가 실패했습니다"
healthy || fail "AI 서버 이미지가 없을 때 health 실패"

echo "== AI 서버를 켜고, 포트는 열지 않는다"
docker build -q -t "$repository-ai:stub" - >/dev/null <<EOF
FROM $image
ENTRYPOINT ["sleep", "600"]
EOF
AI_IMAGE=$repository-ai:stub deploy "$repository:v3" || fail "AI 서버를 켠 배포 실패"
[[ $(docker inspect -f '{{.State.Running}}' typem-ai-1) == true ]] || fail "AI 서버가 켜지지 않았습니다"
[[ -z $(docker port typem-ai-1) ]] || fail "AI 서버 포트가 열려 있습니다"
healthy || fail "AI 서버를 켠 뒤 health 실패"

docker stats --no-stream --format '{{.Name}} {{.MemUsage}}'
echo "모든 배포 검사를 통과했습니다."
