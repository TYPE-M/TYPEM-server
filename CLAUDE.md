# TYPE:M 서버

GSM 신입생이 질문에 답하면 맞는 전공을 추천하고, 그 전공의 학습 로드맵을 보여주는 서비스의 백엔드다.

## 기술 스택

Java 21, Spring Boot 4, Gradle(Groovy), Spring Data JPA, MySQL 8.4, Spring Security + JWT(jjwt), DataGSM OAuth SDK, springdoc-openapi, Checkstyle, Spotless. 버전은 `build.gradle`을 본다.

Spring Boot 4는 Jackson 3을 쓴다. `ObjectMapper`는 `tools.jackson.databind`에서 import한다.

## 패키지 구조

```
com.typem.server
├── domain/{auth,user,test,result,major,roadmap,admin}
│   └── controller, service, repository, entity, dto
└── global
    ├── config      설정 (경로 접두사, Swagger, JPA, AppProperties)
    ├── security    SecurityConfig, JWT 필터
    ├── exception   ErrorCode, BusinessException, 전역 예외 처리
    ├── response    공통 에러 응답
    └── entity      BaseEntity
```

## 명령어

Windows PowerShell에서는 `./gradlew` 대신 `.\gradlew`를 쓴다.

- 로컬 DB: `docker compose up -d`
- 실행: `./gradlew bootRun`
- 빌드(테스트와 검사 포함): `./gradlew build`
- 테스트: `./gradlew test`
- 포맷: `./gradlew spotlessApply`

## 코드 규칙

- Controller에는 비즈니스 로직을 넣지 않는다. Service에 둔다.
- Entity를 응답으로 바로 내보내지 않는다. DTO(`record`)를 쓴다.
- 예외는 `BusinessException(ErrorCode)`로 던지고 `GlobalExceptionHandler`에 맡긴다. Controller에서 try-catch로 응답을 만들지 않는다.
- 새 기능에는 테스트를 쓴다. `@SpringBootTest`에는 `@ActiveProfiles("test")`를 붙인다.
- 엔티티는 `BaseEntity`를 상속한다.
- `/api/v1`은 `domain` 패키지의 컨트롤러에 자동으로 붙는다. 매핑에 직접 쓰지 않는다.
- `SecurityConfig`에 공개로 적지 않은 경로는 로그인이 필요하다.
- 설정 값은 `application.yml`과 `AppProperties`로 읽는다. 환경 변수를 추가하면 `.env.example`, `application-test.yml`, README의 표도 고친다.

## Git 규칙

- 브랜치: `master`(출시), `develop`(개발), `feature/기능명`, `release/버전`, `hotfix/내용`
- 작업은 `develop`에서 분기하고 `develop`으로 PR을 보낸다. `hotfix`만 `master`에서 분기한다.
- PR 제목: `[feat] 작업 내용`
- 커밋: `feat: 작업 내용`. 타입은 feat, fix, refactor, style, docs, test, chore

## 금지

- 비밀 값을 코드, 설정 파일, 문서에 적기. `.env`에만 둔다.
- 사용자가 말하지 않았는데 커밋하거나 푸시하기
- `master`와 `develop`에 직접 푸시하기
