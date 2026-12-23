# 배포

`develop`에 푸시되면 GitHub Actions가 학교 서버(GSMSV의 Ubuntu VM)에 자동으로 배포합니다. 지금은 이 VM을 개발 서버로 씁니다.

```
develop 푸시 → 검사 → 이미지 빌드 → GHCR에 푸시 → SSH로 VM 접속 → 새 이미지로 교체 → health 확인
                                                                              └ 실패하면 이전 이미지로 되돌림
```

문서, 이슈와 PR 템플릿, 라벨 설정, `.claude`만 바뀐 푸시는 배포하지 않습니다.

아래 시크릿 5개가 모두 등록되기 전에는 검사만 하고 배포는 건너뜁니다.

## 처음 한 번 해야 할 일

VM은 RAM 4GB, 디스크 20GB, Ubuntu를 기준으로 합니다.

### 1. VM 만들기

1. GSMSV 콘솔에서 Ubuntu VM을 만듭니다.
2. 방화벽 탭에서 SSH 포워딩 포트를 확인합니다. 포트는 VM마다 다릅니다.
3. 내 PC에서 접속해 봅니다.

```bash
ssh -p <SSH 포트> ubuntu@ssh.gsmsv.site
```

접속한 뒤 CPU 종류를 확인합니다. `x86_64`가 아니면 지금 만드는 이미지가 실행되지 않습니다.

```bash
uname -m
```

### 2. Docker 설치 (VM에서)

[Docker 공식 문서](https://docs.docker.com/engine/install/ubuntu/)의 apt 저장소 방식입니다.

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | sudo tee /etc/apt/sources.list.d/docker.list > /dev/null
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
sudo systemctl enable --now docker
sudo usermod -aG docker ubuntu
```

접속을 끊고 다시 접속한 뒤 확인합니다.

```bash
docker run --rm hello-world
docker compose version
```

### 3. .env 만들기 (VM에서)

비밀번호와 JWT 키는 명령어가 무작위로 만들어 넣습니다.

> 이 명령은 처음 한 번만 실행하세요. MySQL 비밀번호는 DB를 처음 만들 때 정해지므로, 나중에 다시 실행하면 서버가 DB에 접속하지 못합니다.

```bash
mkdir -p ~/typem && cd ~/typem
umask 077
[ -e .env ] && echo ".env가 이미 있습니다" || cat > .env <<EOF
DB_NAME=typem
DB_USERNAME=typem
DB_PASSWORD=$(openssl rand -hex 24)
DB_ROOT_PASSWORD=$(openssl rand -hex 24)
JWT_SECRET=$(openssl rand -hex 48)
DATAGSM_CLIENT_ID=
DATAGSM_CLIENT_SECRET=
DATAGSM_REDIRECT_URI=
DATAGSM_ADMIN_REDIRECT_URI=
AI_SERVER_KEY=
CLOUDFLARE_ACCOUNT_ID=
CLOUDFLARE_API_TOKEN=
CLOUDFLARE_MODEL=
FRONTEND_URL=
EOF
nano .env
```

- `FRONTEND_URL`은 꼭 채워야 합니다. 프론트 주소를 끝에 `/` 없이 적습니다.
- 나머지 빈 값은 해당 기능을 배포할 때 채웁니다.
- 값에 `$`, `#`, 따옴표, 공백이 들어 있으면 작은따옴표로 감쌉니다. 예: `CLOUDFLARE_API_TOKEN='값'`
- 이 파일은 VM에만 둡니다. GitHub나 메신저에 올리지 않습니다.

### 4. 배포 키 만들기 (내 PC에서)

배포에만 쓰는 SSH 키를 새로 만듭니다. 개인 키를 같이 쓰지 않습니다. GitHub Actions가 써야 하므로 암호는 비워 둡니다. (암호를 물으면 Enter를 두 번 누릅니다)

```bash
ssh-keygen -t ed25519 -f typem_deploy -C typem-deploy
```

`typem_deploy`(개인 키)와 `typem_deploy.pub`(공개 키)가 만들어집니다. **저장소 폴더 안에서 만들지 마세요.**

`typem_deploy.pub`의 내용 한 줄을 복사해 **VM에서** 등록합니다. 앞에 `restrict`를 붙이면 이 키로는 포트 포워딩 등을 할 수 없습니다.

```bash
mkdir -p ~/.ssh && chmod 700 ~/.ssh
echo 'restrict <typem_deploy.pub 내용>' >> ~/.ssh/authorized_keys
chmod 600 ~/.ssh/authorized_keys
```

내 PC에서 키로 접속되는지 확인합니다. `ok`가 나오면 됩니다.

```bash
ssh -i typem_deploy -o IdentitiesOnly=yes -p <SSH 포트> ubuntu@ssh.gsmsv.site "echo ok"
```

### 5. 호스트 키 확인 (내 PC에서)

배포할 때 엉뚱한 서버에 접속하지 않도록 서버의 호스트 키를 미리 등록합니다.

```bash
ssh-keyscan -p <SSH 포트> ssh.gsmsv.site
```

`#`으로 시작하지 않는 줄이 `DEPLOY_KNOWN_HOSTS`에 넣을 값입니다. `[ssh.gsmsv.site]:<SSH 포트> ssh-ed25519 ...`처럼 생겼습니다. 아무것도 나오지 않으면 다시 실행합니다.

VM에서 아래 명령을 실행해, 위에서 나온 `ssh-ed25519` 뒤의 값과 같은지 비교합니다. 다르면 등록하지 말고 GSMSV 담당자에게 확인합니다.

```bash
cat /etc/ssh/ssh_host_ed25519_key.pub
```

### 6. GitHub 시크릿 등록

저장소의 **Settings → Secrets and variables → Actions → New repository secret**에서 등록합니다.

| 이름 | 값 |
|---|---|
| `DEPLOY_HOST` | `ssh.gsmsv.site` |
| `DEPLOY_PORT` | 1번에서 확인한 SSH 포트 |
| `DEPLOY_USER` | `ubuntu` |
| `DEPLOY_SSH_KEY` | `typem_deploy`(개인 키) 파일의 전체 내용. `BEGIN`과 `END` 줄도 포함 |
| `DEPLOY_KNOWN_HOSTS` | 5번에서 확인한 줄 |

등록했으면 내 PC의 `typem_deploy` 파일은 안전한 곳에 옮기거나 지웁니다.

### 7. HTTPS 주소 연결

GSMSV 콘솔의 HTTPS 탭에서 서브도메인과 내부 포트 `8080`을 등록합니다. `https://<서브도메인>.https.gsmsv.site`로 연결되고 인증서는 GSMSV가 처리하므로, VM에 Nginx를 설치하지 않아도 됩니다.

### 8. 첫 배포

저장소의 **Actions → Deploy → Run workflow**에서 `develop`을 골라 실행합니다. 끝나면 아래 주소를 열어 `"status":"UP"`이 보이는지 확인합니다.

```
https://<서브도메인>.https.gsmsv.site/actuator/health
```

## AI 서버 켜기

AI 서버([TYPEM-ai](https://github.com/TYPE-M/TYPEM-ai))는 배포할 때 같은 VM에 함께 켜집니다. 켜지지 않아도 배포는 성공하고, 기본 문항과 기본 추천 이유로 동작합니다.

1. **이미지 권한 (처음 한 번):** GitHub의 TYPE-M 조직 → **Packages → typem-ai → Package settings → Manage Actions access**에서 `TYPEM-server`를 `Read`로 추가합니다.
2. **VM의 `~/typem/.env`에 추가:** 이미 있는 이름은 값만 채웁니다. `AI_SERVER_KEY`는 `openssl rand -hex 32`로 만듭니다.

```
AI_SERVER_KEY=
CLOUDFLARE_ACCOUNT_ID=
CLOUDFLARE_API_TOKEN=
CLOUDFLARE_MODEL=@cf/google/gemma-4-26b-a4b-it
```

3. **Actions → Deploy → Run workflow**로 다시 배포합니다. 로그에 `AI 서버를 켰습니다.`가 나오면 됩니다.

TYPEM-ai를 고쳤을 때도 이미지가 올라간 뒤 Deploy를 다시 실행하면 새 이미지로 바뀝니다. 문제가 있으면 VM에서 `docker logs --tail 100 typem-ai-1`을 봅니다.

## 30일마다: VM 연장

**VM은 30일마다 만료됩니다.** 만료되기 전에 GSMSV 콘솔에서 연장해야 합니다. 팀 캘린더에 25일마다 반복되는 알림을 등록해 두세요.

만료되면 DB 데이터를 되찾지 못할 수 있으니, 중요한 데이터가 있으면 연장할 때 백업도 해 둡니다. VM에서 실행합니다.

```bash
cd ~/typem && umask 077
docker exec typem-mysql-1 sh -c 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD exec mysqldump -u root --single-transaction "$MYSQL_DATABASE"' > backup-$(date +%F).sql
```

파일을 내 PC로 옮깁니다. 개인정보가 들어 있을 수 있으니 저장소에 올리지 않습니다.

```bash
scp -P <SSH 포트> "ubuntu@ssh.gsmsv.site:typem/backup-*.sql" .
```

VM을 새로 만들었다면 "처음 한 번 해야 할 일"을 처음부터 다시 하고, 바뀐 시크릿(`DEPLOY_PORT`, `DEPLOY_KNOWN_HOSTS` 등)도 고칩니다.

## 출시할 때: master로 바꾸기

`.github/workflows/deploy.yml`에서 **두 곳**을 `master`로 바꿉니다.

```yaml
on:
  push:
    branches: [master]    # develop → master
  workflow_dispatch:

env:
  DEPLOY_BRANCH: master   # develop → master
```

수동 실행도 `DEPLOY_BRANCH`에 적은 브랜치에서만 됩니다. 바꾼 파일이 `develop`과 `master`에 모두 들어가야 적용됩니다.

개발 서버를 그대로 남겨 두려면 운영용 VM을 따로 만들고 시크릿도 나눠야 하므로, 그때 워크플로우를 함께 고칩니다.

## DB 테이블 바꾸기 (Flyway)

서버는 켜질 때 `src/main/resources/db/migration`의 SQL을 순서대로 실행하고, 엔티티와 테이블이 맞는지 확인합니다. 맞지 않으면 켜지지 않습니다.

- 엔티티를 추가하거나 바꾸면 `V1__create_users.sql`처럼 번호를 하나씩 올린 파일을 함께 추가합니다.
- 한 번 배포한 파일은 고치지 않습니다. 고칠 것이 있으면 새 파일을 추가합니다.
- **되돌리기는 이미지만 되돌리고 DB는 되돌리지 않습니다.** 이전 버전 서버도 동작하도록, 컬럼을 지우거나 이름을 바꾸는 일은 코드에서 쓰지 않게 배포한 다음에 따로 합니다.

## 문제가 생겼을 때

Actions 로그는 누구나 볼 수 있어서 서버 로그를 남기지 않습니다. VM에 접속해서 확인합니다.

| 하고 싶은 일 | VM에서 실행할 명령 |
|---|---|
| 상태 보기 | `docker ps -a` |
| 서버 로그 보기 | `docker logs --tail 200 typem-server-1` |
| 실패한 배포의 로그 보기 | `less ~/typem/failed.log` |
| 메모리 보기 | `docker stats --no-stream` |
| 디스크 보기 | `df -h /` |

- **배포가 건너뛰어졌다:** 시크릿이 빠졌습니다. 실행 화면의 경고에 빠진 이름이 나옵니다.
- **SSH 연결이 3번 모두 끊긴다:** VM이 켜져 있는지, 만료되지 않았는지, SSH 포트가 그대로인지 확인합니다.
- **`Host key verification failed`:** VM을 새로 만들었다면 5번을 다시 합니다. 그런 적이 없다면 확인을 끄지 말고 원인부터 찾습니다.
- **`.env`를 고쳤다:** Actions에서 Deploy를 다시 실행하면 적용됩니다.
- **관리자 웹 로그인이 502다:** DataGSM에 관리자 웹 주소를 등록하고, VM의 `.env`에 `DATAGSM_ADMIN_REDIRECT_URI`를 넣은 뒤 Deploy를 다시 실행합니다.
- **관리자를 지정하고 싶다:** 그 사람이 한 번 로그인한 뒤 DB의 `users` 테이블에서 `role`을 `ADMIN`으로 바꿉니다. 다시 로그인하지 않아도 바로 적용됩니다.
- **Flyway 마이그레이션이 실패했다:** MySQL은 실패한 SQL의 앞부분을 되돌리지 않습니다. 이전 이미지로 되돌려도 켜지지 않을 수 있으니, `failed.log`를 보고 DB를 직접 정리해야 합니다.

VM의 `~/typem`에는 `current`(지금 배포), `previous`(직전 배포), `next`(방금 받은 배포 파일)가 있습니다. 이미지는 지금 것과 직전 것만 남기고 지웁니다.
