CREATE TABLE majors (
    id            VARCHAR(30)  NOT NULL,
    name          VARCHAR(50)  NOT NULL,
    track         VARCHAR(20)  NOT NULL COMMENT 'GENERAL, SKILL',
    description   VARCHAR(500) NULL COMMENT '하는 일',
    senior_advice TEXT         NULL COMMENT '선배 조언',
    sort_order    INT          NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id)
) DEFAULT CHARSET = utf8mb4;

CREATE TABLE major_core_skills (
    major_id   VARCHAR(30)  NOT NULL,
    sort_order INT          NOT NULL,
    name       VARCHAR(100) NOT NULL,
    PRIMARY KEY (major_id, sort_order),
    CONSTRAINT fk_major_core_skills_major FOREIGN KEY (major_id) REFERENCES majors (id)
) DEFAULT CHARSET = utf8mb4;

CREATE TABLE roadmap_stages (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    major_id     VARCHAR(30)  NOT NULL,
    stage_number INT          NOT NULL COMMENT '전공 안에서의 단계 번호. 1부터 시작',
    title        VARCHAR(100) NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_roadmap_stages_major_stage UNIQUE (major_id, stage_number),
    CONSTRAINT fk_roadmap_stages_major FOREIGN KEY (major_id) REFERENCES majors (id)
) DEFAULT CHARSET = utf8mb4;

CREATE TABLE roadmap_items (
    id             VARCHAR(30)   NOT NULL COMMENT '체크 기록에 쓰므로 한 번 정하면 바꾸지 않는다. 예: fe-1-1',
    stage_id       BIGINT        NOT NULL,
    content        VARCHAR(255)  NOT NULL,
    resource_title VARCHAR(255)  NULL,
    resource_url   VARCHAR(1000) NULL,
    sort_order     INT           NOT NULL,
    created_at     DATETIME(6)   NOT NULL,
    updated_at     DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_roadmap_items_stage FOREIGN KEY (stage_id) REFERENCES roadmap_stages (id),
    CONSTRAINT ck_roadmap_items_resource
        CHECK ((resource_title IS NULL) = (resource_url IS NULL))
) DEFAULT CHARSET = utf8mb4;
