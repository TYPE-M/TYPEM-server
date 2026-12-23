-- 순서를 확인하려고 일부러 sort_order와 다른 순서로 넣는다.
INSERT INTO majors (id, name, track, description, senior_advice, sort_order, created_at, updated_at)
VALUES
    ('security', '사이버 보안', 'SKILL', '보안 설명', NULL, 3, NOW(), NOW()),
    ('ios', 'iOS', 'GENERAL', NULL, NULL, 2, NOW(), NOW()),
    ('frontend', '프론트엔드', 'GENERAL', '프론트 설명', '선배 조언', 1, NOW(), NOW());

INSERT INTO major_core_skills (major_id, sort_order, name)
VALUES ('frontend', 1, 'React'), ('frontend', 0, 'JavaScript');
