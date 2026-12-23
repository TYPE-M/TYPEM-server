ALTER TABLE questions
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE COMMENT 'FALSE면 새 검사에 내지 않는다' AFTER sort_order;

ALTER TABLE majors
    ADD COLUMN detail VARCHAR(1000) NULL COMMENT '하는 일을 자세히 쓴 글' AFTER description;
