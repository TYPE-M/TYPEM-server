CREATE TABLE questions (
    id         VARCHAR(30)  NOT NULL COMMENT '예: type-general-1, frontend-1',
    track      VARCHAR(20)  NOT NULL COMMENT 'GENERAL, SKILL',
    major_id   VARCHAR(30)  NULL COMMENT 'NULL이면 성향 문항',
    text       VARCHAR(255) NOT NULL,
    sort_order INT          NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_questions_major FOREIGN KEY (major_id) REFERENCES majors (id)
) DEFAULT CHARSET = utf8mb4;

CREATE TABLE tests (
    id         VARCHAR(36) NOT NULL COMMENT '추측할 수 없는 UUID',
    phase      VARCHAR(20) NOT NULL COMMENT 'TYPE, MAJOR',
    track      VARCHAR(20) NULL COMMENT 'GENERAL, SKILL. 성향 검사가 끝나기 전에는 NULL',
    type_tie   BOOLEAN     NOT NULL COMMENT '성향 점수가 동점이라 사용자가 직접 골랐는지',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id)
) DEFAULT CHARSET = utf8mb4;

CREATE TABLE test_questions (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    test_id         VARCHAR(36)  NOT NULL,
    question_number INT          NOT NULL COMMENT '검사 안에서 낸 순서. 1부터 시작',
    source          VARCHAR(20)  NOT NULL COMMENT 'BANK, AI',
    question_id     VARCHAR(30)  NULL COMMENT '기본 문항 id. AI 문항이면 NULL',
    track           VARCHAR(20)  NOT NULL COMMENT 'GENERAL, SKILL',
    major_id        VARCHAR(30)  NULL COMMENT 'NULL이면 성향 문항',
    text            VARCHAR(255) NOT NULL COMMENT '낸 당시의 문장',
    answer          INT          NULL COMMENT '1~5. 아직 답하지 않았으면 NULL',
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_test_questions_test_number UNIQUE (test_id, question_number),
    CONSTRAINT uk_test_questions_test_question UNIQUE (test_id, question_id),
    CONSTRAINT fk_test_questions_test FOREIGN KEY (test_id) REFERENCES tests (id),
    CONSTRAINT fk_test_questions_question FOREIGN KEY (question_id) REFERENCES questions (id),
    CONSTRAINT fk_test_questions_major FOREIGN KEY (major_id) REFERENCES majors (id),
    CONSTRAINT ck_test_questions_answer CHECK (answer BETWEEN 1 AND 5)
) DEFAULT CHARSET = utf8mb4;

CREATE TABLE results (
    id         VARCHAR(36)   NOT NULL COMMENT '공유 링크에 쓰는 UUID. 검사 id와 다르다',
    test_id    VARCHAR(36)   NOT NULL,
    user_id    BIGINT        NULL COMMENT '로그인하지 않았으면 NULL',
    track      VARCHAR(20)   NOT NULL COMMENT 'GENERAL, SKILL',
    reason     VARCHAR(1000) NOT NULL COMMENT '추천 이유',
    created_at DATETIME(6)   NOT NULL,
    updated_at DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_results_test UNIQUE (test_id),
    CONSTRAINT fk_results_test FOREIGN KEY (test_id) REFERENCES tests (id),
    CONSTRAINT fk_results_user FOREIGN KEY (user_id) REFERENCES users (id)
) DEFAULT CHARSET = utf8mb4;

CREATE TABLE result_scores (
    result_id   VARCHAR(36) NOT NULL,
    major_id    VARCHAR(30) NOT NULL,
    fit         INT         NOT NULL COMMENT '적합도 0~100',
    rank_number INT         NOT NULL COMMENT '순위. 1부터 시작',
    PRIMARY KEY (result_id, major_id),
    CONSTRAINT fk_result_scores_result FOREIGN KEY (result_id) REFERENCES results (id),
    CONSTRAINT fk_result_scores_major FOREIGN KEY (major_id) REFERENCES majors (id)
) DEFAULT CHARSET = utf8mb4;
