#!/usr/bin/env bash
# ssh를 실행하고, 연결이 끊긴 경우(종료 코드 255)에만 3번까지 다시 시도한다.
# 원격 명령이 실패한 경우에는 다시 시도하지 않는다. 표준 입력은 시도할 때마다 처음부터 다시 보낸다.
#
#   echo 입력 | ssh-retry.sh <ssh 인자...>
set -uo pipefail
umask 077

input=$(mktemp)
trap 'rm -f "$input"' EXIT
cat >"$input"

for attempt in 1 2 3; do
    status=0
    ssh "$@" <"$input" || status=$?
    if ((status != 255)); then
        exit "$status"
    fi
    echo "SSH 연결이 끊겼습니다. ($attempt/3)" >&2
    if ((attempt < 3)); then
        sleep "${SSH_RETRY_DELAY:-5}"
    fi
done
exit 255
