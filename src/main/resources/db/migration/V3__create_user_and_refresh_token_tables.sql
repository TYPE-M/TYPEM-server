CREATE TABLE users (
    id                 BIGINT      NOT NULL AUTO_INCREMENT,
    datagsm_account_id BIGINT      NOT NULL COMMENT 'DataGSM 계정 id',
    name               VARCHAR(50) NULL COMMENT 'DataGSM에 학생, 선생님 정보가 없으면 NULL',
    grade              INT         NULL COMMENT '학생이 아니면 NULL',
    role               VARCHAR(20) NOT NULL COMMENT 'USER, ADMIN. DataGSM의 role과 관계없다',
    created_at         DATETIME(6) NOT NULL,
    updated_at         DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_datagsm_account_id UNIQUE (datagsm_account_id)
) DEFAULT CHARSET = utf8mb4;

CREATE TABLE refresh_tokens (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    token_hash VARCHAR(64) NOT NULL COMMENT '토큰 원문의 SHA-256 해시',
    expires_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id)
) DEFAULT CHARSET = utf8mb4;
