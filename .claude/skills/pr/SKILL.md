---
name: pr
description: PR 템플릿에 맞춰 제목과 본문을 쓰고, 사용자가 확인하면 develop으로 PR을 만든다. PR을 만들어 달라고 할 때 사용한다.
argument-hint: "[이슈 번호]"
---

# PR 만들기

이슈 번호: $ARGUMENTS

1. 현재 브랜치를 확인한다. `master`나 `develop`이면 멈춘다. 커밋하지 않은 변경이 있으면 알린다.
2. `git fetch origin` 후 `git log origin/develop..HEAD`와 `git diff origin/develop...HEAD`로 PR에 들어갈 내용을 모두 읽는다.
3. `./gradlew build`를 실행한다. 실패하면 PR을 만들지 않고 결과를 알린다.
4. 제목과 본문을 쓴다.
   - 제목: `[타입] 작업 내용` (예: `[feat] DataGSM 로그인 API 구현`). 타입은 feat, fix, refactor, style, docs, test, chore 중 하나다. 라벨은 제목의 타입을 보고 자동으로 붙으므로 직접 붙이지 않는다.
   - 본문: `.github/pull_request_template.md`의 제목과 순서를 그대로 쓴다. 이슈 번호가 있으면 "연관된 이슈"에 `Closes #번호`를 넣고, 없으면 물어본다.
   - 실제로 확인한 것만 적는다. API를 직접 호출해 보지 않았으면 테스트 결과에 그렇게 적는다.
5. 제목, 본문, 대상 브랜치(`develop`)를 보여주고 확인을 받는다. **확인받기 전에는 푸시도 PR 생성도 하지 않는다.**
6. 확인받으면 `git push -u origin <브랜치>`로 올리고 `gh pr create --base develop`으로 만든 뒤 주소를 알려준다.

`hotfix/` 브랜치는 `master`에서 분기하므로 대상 브랜치를 사용자에게 물어본다.
