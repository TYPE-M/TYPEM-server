CREATE TABLE roadmap_checks (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    item_id    VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL COMMENT '체크한 시각. 해제하면 행을 지운다',
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_roadmap_checks_user_item UNIQUE (user_id, item_id),
    CONSTRAINT fk_roadmap_checks_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_roadmap_checks_item FOREIGN KEY (item_id) REFERENCES roadmap_items (id)
) DEFAULT CHARSET = utf8mb4;
