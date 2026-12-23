---
name: new-api
description: API 하나를 Controller, Service, Repository, DTO, 테스트까지 TYPE:M 구조에 맞게 만든다. 새 API나 엔드포인트를 추가해 달라고 할 때 사용한다.
argument-hint: "[메서드] [경로] [설명]"
---

# 새 API 만들기

요청: $ARGUMENTS

## 1. 확인

- 메서드, 경로, 권한(누구나/로그인/관리자), 요청과 응답 필드를 정리한다. 빠진 것이 있으면 지어내지 말고 물어본다.
- 같은 도메인의 기존 코드를 먼저 읽고 이름과 방식을 맞춘다.

## 2. 구현

위치는 `com.typem.server.domain.<도메인>` 아래다.

| 패키지 | 규칙 |
|---|---|
| `controller` | `@RestController`. 요청을 받아 서비스에 넘기고 DTO를 반환한다. 비즈니스 로직은 넣지 않는다. |
| `service` | 비즈니스 로직. 조회는 `@Transactional(readOnly = true)`, 변경은 `@Transactional`. |
| `repository` | `JpaRepository`를 상속한다. 연관 데이터를 함께 쓰면 N+1이 생기지 않는지 확인한다. |
| `entity` | `BaseEntity`를 상속한다. setter 대신 의미 있는 이름의 메서드를 둔다. |
| `dto` | `record`로 만든다. 요청 DTO에는 검증 애너테이션을 붙이고 컨트롤러에서 `@Valid`로 받는다. |

- 경로에 `/api/v1`을 쓰지 않는다. `WebConfig`가 자동으로 붙인다.
- 에러는 `throw new BusinessException(ErrorCode.XXX)`로 던지고, 맞는 코드가 없으면 `ErrorCode`에 추가한다.
- 로그인 없이 여는 새 경로면 `SecurityConfig`의 `PUBLIC_API`에 있는지 확인한다. 목록에 없으면 로그인이 필요하다.
- 엔티티를 추가하거나 바꾸면 `src/main/resources/db/migration`에 `V번호__설명.sql`을 추가한다. 번호는 가장 큰 번호 다음을 쓴다.
- 처음 파일을 넣는 폴더의 `.gitkeep`은 지운다.

## 3. 테스트

- 서비스: 정상 동작과 실패하는 경우
- 컨트롤러: 응답 형식, 입력값 검증, 권한(401/403)
- `@SpringBootTest`를 쓰면 `@ActiveProfiles("test")`를 붙인다.

## 4. 마무리

`./gradlew spotlessApply`와 `./gradlew build`를 통과시킨 뒤, 만든 파일과 API를 요약한다. 커밋은 하지 않는다.
