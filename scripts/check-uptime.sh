#!/usr/bin/env bash
# 배포된 사이트가 살아 있는지 밖에서 확인한다. 문제가 있으면 내용을 출력하고 1로 끝난다.
#
# 로그인 주소는 백엔드가 만들어 주므로, DataGSM으로 넘어가면 웹과 백엔드가 모두 살아 있는 것이다.
set -uo pipefail

CLIENT_URL=${CLIENT_URL:-https://typem.https.gsmsv.site}
ADMIN_URL=${ADMIN_URL:-https://typem-admin.https.gsmsv.site}
RETRY_DELAY=${RETRY_DELAY:-20}
LOGIN='^30[1278] https://oauth\.authorization\.datagsm\.kr/'

# check <이름> <주소> <나와야 하는 결과>
check() {
    local result
    for attempt in 1 2 3; do
        result=$(curl -sS -m 15 -o /dev/null -w '%{http_code} %{redirect_url}' "$2" 2>/dev/null)
        [[ $result =~ $3 ]] && return 0
        ((attempt < 3)) && sleep "$RETRY_DELAY"
    done
    echo "- $1: 응답 코드 ${result%% *}"
    return 1
}

failed=0
check "client 첫 화면" "$CLIENT_URL/" '^200 ' || failed=1
check "client 로그인 (백엔드 연결)" "$CLIENT_URL/login" "$LOGIN" || failed=1
check "admin 로그인 (백엔드 연결)" "$ADMIN_URL/login/start" "$LOGIN" || failed=1
exit "$failed"
