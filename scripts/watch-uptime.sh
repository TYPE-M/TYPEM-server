#!/usr/bin/env bash
# VM에서 사이트를 확인하고, 멈추거나 다시 살아나면 Discord로 알린다.
# check-uptime.sh와 함께 ~/typem-uptime에 두고 cron이 5분마다 실행한다.
# VM이 통째로 꺼지면 이 스크립트도 멈춘다. 그때는 GitHub Actions(uptime.yml)가 알린다.
#
#   watch-uptime.sh          확인하고, 결과가 달라졌으면 알린다
#   watch-uptime.sh --test   테스트 알림을 보낸다
#
# Discord 웹후크 주소는 ~/typem-uptime/webhook에 한 줄로 적는다. (chmod 600)
set -uo pipefail

cd "$(dirname "$0")" || exit 1

send() {
    [[ -s webhook ]] || { echo "webhook 파일이 없어 알림을 보내지 못했습니다."; return 1; }
    # 주소가 프로세스 목록에 보이지 않게 표준 입력으로 넘긴다.
    printf 'url = "%s"\n' "$(tr -d '[:space:]' <webhook)" |
        curl -fsS -m 15 -o /dev/null -K - --form-string "content=$1"
}

if [[ ${1:-} == --test ]]; then
    send '🔔 VM에서 보낸 테스트 알림입니다.'
    exit
fi

# 앞선 확인이 아직 끝나지 않았으면 이번에는 건너뛴다.
exec 9>.lock
flock -n 9 || exit 0

# 배포 중에는 잠깐 멈출 수 있으므로 확인하지 않는다.
for lock in ~/typem/.lock ~/typem-client/.lock ~/typem-admin/.lock; do
    [[ -e $lock ]] || continue
    flock -n "$lock" true || exit 0
done

now=up
result=$(./check-uptime.sh) || now=down
before=$(cat state 2>/dev/null || echo up)
[[ $now == "$before" ]] && exit 0

if [[ $now == down ]]; then
    message=$(printf '🔴 TYPE:M 서버에 문제가 있어요.\n%s' "$result")
else
    message='🟢 TYPE:M 서버가 다시 정상이에요.'
fi
echo "$(date -Is) $before -> $now $result"
# 보내지 못했으면 상태를 남기지 않아 다음 확인 때 다시 보낸다.
send "$message" && echo "$now" >state
