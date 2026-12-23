---
name: issue
description: 제목과 라벨 규칙에 맞춰 GitHub 이슈의 제목, 본문, 라벨을 쓰고, 사용자가 확인하면 만든다. 이슈를 만들어 달라고 할 때 사용한다.
argument-hint: "[이슈 내용]"
---

# 이슈 만들기

내용: $ARGUMENTS

1. `gh issue list --state open`으로 같은 이슈가 이미 있는지 확인한다. 있으면 알리고 멈춘다.
2. 제목을 `[타입] 내용`으로 쓰고 라벨을 고른다.

   | 타입 | 언제 | 라벨 |
   |---|---|---|
   | feat | 새로운 기능 추가 | enhancement |
   | fix | 버그 수정 | bug |
   | refactor | 기능 변경 없는 코드 리팩토링 | refactor |
   | style | 코드 스타일 변경 | 없음 |
   | docs | 문서 수정 | documentation |
   | test | 테스트 코드 추가/수정 | test |
   | chore | 빌드, 설정 파일 수정 | chore |

3. 본문은 `.github/ISSUE_TEMPLATE/`에서 맞는 양식(feat는 `feature.yml`, fix는 `bug.yml`, 나머지는 `chore.yml`)의 항목을 `### 항목 이름`으로 적는다. 모르는 내용은 지어내지 말고 물어본다.
4. 공개 저장소이므로 비밀 값과 개인정보를 넣지 않는다.
5. 제목, 본문, 라벨을 보여주고 확인을 받는다. **확인받기 전에는 만들지 않는다.**
6. 확인받으면 본문을 임시 파일로 저장해 `gh issue create --title ... --body-file ... --label ...`로 만들고 주소를 알려준다. style은 `--label`을 빼고, 없는 라벨을 새로 만들지 않는다.
