ALTER TABLE majors
    ADD COLUMN content_version BIGINT NOT NULL DEFAULT 1 COMMENT '전공 글을 저장할 때마다 1씩 는다' AFTER sort_order,
    ADD COLUMN roadmap_version BIGINT NOT NULL DEFAULT 1 COMMENT '로드맵을 저장할 때마다 1씩 는다' AFTER content_version;
