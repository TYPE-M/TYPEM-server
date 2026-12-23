# TYPE:M

질문에 답하면 맞는 전공을 추천하고, 그 전공의 학습 로드맵까지 보여주는 서비스

이 저장소는 TYPE:M의 백엔드 서버입니다.

## 이름의 뜻

유형을 뜻하는 **TYPE**과 GSM의 M, **Meister**를 합친 이름입니다.

> 너는 어떤 타입의 마이스터야?

## 주요 기능

지금은 기초 세팅만 끝난 상태이고, 아래 기능은 모두 구현 예정입니다.

| 기능 | 상태 |
|---|---|
| 전공 매칭 검사 | 예정 |
| AI 맞춤 질문 | 예정 |
| 상위 3개 전공 결과 | 예정 |
| 전공별 학습 로드맵 | 예정 |
| 전공 도감 | 예정 |
| DataGSM 로그인 | 예정 |
| 결과 공유 | 예정 |

## 기술 스택

### 백엔드

| 기술 | 버전 |
|---|---|
| Java | 21 |
| Spring Boot (Web MVC, Validation, Data JPA, Security, Actuator) | 4.2.1 |
| jjwt | 0.13.0 |
| DataGSM OAuth SDK | 2.1.0 |
| Lombok, Flyway, MySQL Connector/J | Spring Boot가 관리 |

### 인프라

| 기술 | 버전 |
|---|---|
| MySQL | 8.4 |
| Docker | - |
| GitHub Actions | - |

### 개발도구

| 기술 | 버전 |
|---|---|
| Gradle | 9.9.4 |
| springdoc-openapi (Swagger) | 3.3.0 |
| Checkstyle | 14.5.0 |
| Spotless | 8.12.0 |

## 시작하기

### 1. 필요한 프로그램

- [JDK 21](https://adoptium.net/temurin/releases/?version=21)
- [Docker Desktop](https://www.docker.com/products/docker-desktop/)

Gradle은 따로 설치하지 않아도 됩니다. Windows 명령어는 PowerShell 기준입니다.

### 2. 저장소 받기

```bash
git clone https://github.com/TYPE-M/TYPEM-server.git
cd TYPEM-server
```

### 3. .env 만들기

Windows

```powershell
Copy-Item .env.example .env
```

Mac

```bash
cp .env.example .env
```

`.env`를 열어 `DB_PASSWORD`, `DB_ROOT_PASSWORD`, `JWT_SECRET`을 채웁니다. DB 비밀번호 두 개는 로컬에서만 쓰므로 원하는 값으로 정하면 됩니다. 나머지 빈 값은 비워 둬도 서버가 실행됩니다.

`JWT_SECRET`은 32자 이상이어야 하고, 아래 명령어로 만들 수 있습니다.

Windows

```powershell
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

Mac

```bash
openssl rand -base64 48
```

### 4. MySQL 켜기

Docker Desktop을 실행한 뒤 입력합니다. Windows와 Mac이 같습니다.

```bash
docker compose up -d --wait
```

PC에 이미 설치된 MySQL과 겹치지 않도록 3307 포트를 씁니다. 끌 때는 `docker compose down`을 입력합니다.

> DB 이름이나 비밀번호는 MySQL을 처음 켤 때만 적용됩니다. 나중에 바꿨다면 `docker compose down -v`로 지우고 다시 켜야 합니다. 이때 로컬 DB 데이터도 모두 지워집니다.

### 5. 서버 실행

Windows

```powershell
.\gradlew bootRun
```

Mac

```bash
./gradlew bootRun
```

### 6. 확인

- Swagger: <http://localhost:8080/swagger-ui/index.html>
- 서버 상태: <http://localhost:8080/actuator/health> (`"status":"UP"`이 보이면 정상)

### 자주 쓰는 명령어

Windows PowerShell에서는 `./gradlew` 대신 `.\gradlew`를 씁니다.

| 명령어 | 하는 일 |
|---|---|
| `./gradlew build` | 빌드, 테스트, Checkstyle, Spotless 검사 |
| `./gradlew test` | 테스트 (DB를 켜지 않아도 됨) |
| `./gradlew spotlessApply` | 코드 포맷 자동 정리 |
| `./gradlew checkstyleMain` | 코드 작성 규칙 검사 |

## 환경 변수

로컬에서는 프로젝트의 `.env`에서, 학교 서버에서는 VM의 `~/typem/.env`에서 읽습니다. `.env`는 Git에 올리지 않습니다.

| 이름 | 설명 | 예시 |
|---|---|---|
| `DB_HOST` | DB 주소 | `localhost` |
| `DB_PORT` | DB 포트 | `3307` |
| `DB_NAME` | DB 이름 | `typem` |
| `DB_USERNAME` | DB 사용자 (`root` 불가) | `typem` |
| `DB_PASSWORD` | DB 비밀번호 | `원하는-비밀번호` |
| `DB_ROOT_PASSWORD` | 로컬 MySQL의 root 비밀번호 (docker-compose 전용) | `원하는-비밀번호` |
| `JWT_SECRET` | JWT 서명 키 (32자 이상) | `32자-이상의-무작위-문자열` |
| `DATAGSM_CLIENT_ID` | DataGSM OAuth 클라이언트 ID | `발급받은-클라이언트-ID` |
| `DATAGSM_CLIENT_SECRET` | DataGSM OAuth 클라이언트 시크릿 | `발급받은-클라이언트-시크릿` |
| `DATAGSM_REDIRECT_URI` | DataGSM 로그인 후 돌아올 주소 | `DataGSM에-등록한-주소` |
| `LLM_API_KEY` | LLM API 키 | `발급받은-API-키` |
| `FRONTEND_URL` | CORS로 허용할 프론트 주소 (끝에 `/` 없이) | `http://localhost:3000` |

## 폴더 구조

```
TYPEM-server
├── .claude                  Claude Code 팀 공용 설정
│   ├── agents               코드 리뷰어
│   ├── hooks                작업이 끝나면 포맷을 맞추는 훅
│   ├── skills               new-api, commit, issue, pr
│   └── settings.json
├── .github
│   ├── ISSUE_TEMPLATE       이슈 양식
│   ├── workflows/ci.yml     PR 검사
│   ├── workflows/label.yml  이슈와 PR 라벨 자동 설정
│   ├── workflows/deploy.yml 학교 서버 배포
│   └── pull_request_template.md
├── config/checkstyle        Checkstyle 규칙
├── docs/deploy.md           배포 문서
├── gradle/wrapper
├── scripts                  배포 스크립트
├── src
│   ├── main
│   │   ├── java/com/typem/server
│   │   │   ├── domain
│   │   │   │   ├── auth     인증
│   │   │   │   ├── user     사용자
│   │   │   │   ├── test     검사
│   │   │   │   ├── result   검사 결과
│   │   │   │   ├── major    전공
│   │   │   │   ├── roadmap  로드맵
│   │   │   │   └── admin    관리자
│   │   │   ├── global
│   │   │   │   ├── config     경로 접두사, Swagger, JPA, 환경 변수
│   │   │   │   ├── entity     BaseEntity
│   │   │   │   ├── exception  에러 코드, 전역 예외 처리
│   │   │   │   ├── response   공통 에러 응답
│   │   │   │   └── security   Spring Security, JWT 필터
│   │   │   └── ServerApplication.java
│   │   └── resources
│   │       ├── db/migration   DB 테이블을 만드는 SQL (Flyway)
│   │       └── application.yml (공통, local, prod)
│   └── test
├── .env.example
├── build.gradle
├── CLAUDE.md
├── docker-compose.yml       로컬 MySQL
├── docker-compose.prod.yml  학교 서버의 서버와 MySQL
└── Dockerfile               서버 이미지
```

`domain` 아래의 각 폴더는 `controller`, `service`, `repository`, `entity`, `dto`로 나뉩니다. `domain`에 만든 컨트롤러 경로 앞에는 `/api/v1`이 자동으로 붙습니다.

## 협업 규칙

### 브랜치

| 브랜치 | 용도 | 분기하는 곳 |
|---|---|---|
| `master` | 라이브 서버에 출시되는 브랜치 | - |
| `develop` | 다음 출시 버전을 개발하는 브랜치 | - |
| `feature/기능명` | 기능 개발, DB 변경 | `develop` |
| `fix/내용` | 버그와 오류 수정 | `develop` |
| `refactor/내용` | 리팩토링 | `develop` |
| `chore/내용` | 빌드, CI/CD 설정 | `develop` |
| `release/버전` | 출시 준비 | `develop` |
| `hotfix/내용` | 출시된 버전의 버그 수정 | `master` |

작업 종류에 따라 PR이 필요한지 달라집니다.

| 방법 | 작업 |
|---|---|
| 브랜치를 만들고 `develop`으로 PR | API와 기능 개발, 버그와 오류 수정, 리팩토링, DB 변경, 빌드와 CI/CD 설정 |
| `develop`에 바로 커밋 | README와 docs 같은 문서, 이슈와 PR 템플릿, 라벨 설정, CLAUDE.md와 스킬 |

- 둘이 섞여 있으면 브랜치를 만듭니다. 헷갈리면 팀원에게 물어봅니다.
- `hotfix`는 `master`에서 분기합니다.
- `master`에는 직접 푸시하지 않습니다.
- 코멘트를 모두 반영하고 모든 팀원의 Approve를 받은 뒤 Merge합니다.

### 이슈와 PR 제목

`[타입] 작업 내용` 형식으로 씁니다. 예: `[feat] DataGSM 로그인 API 구현`

타입은 아래 커밋 타입과 같고, 라벨은 제목을 보고 자동으로 붙습니다.

### 커밋 타입

`타입: 작업 내용` 형식으로 씁니다. 예: `feat: 전공 목록 조회 API 추가`

| 타입 | 설명 |
|---|---|
| `feat` | 새로운 기능 추가 |
| `fix` | 버그 수정 |
| `refactor` | 기능 변경 없는 코드 리팩토링 |
| `style` | 코드 스타일 변경 (공백, 세미콜론 등) |
| `docs` | 문서 수정 |
| `test` | 테스트 코드 추가/수정 |
| `chore` | 빌드, 설정 파일 수정 |

## 문서

- [배포](docs/deploy.md)
- [API 명세서](https://app.notion.com/p/43f47ce80fdd8071adabdcc03445c0ae)
- [BE 문서](https://app.notion.com/p/43f47ce80fdd80c9bbe7e0bb8f88f6aa)

## 팀원

| 이름 | 역할 | GitHub |
|---|---|---|
| | | |
| | | |
| | | |
