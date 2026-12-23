-- 프론트엔드는 3단계(항목 2개, 1개, 0개), iOS는 1단계. 순서를 확인하려고 섞어서 넣는다.
INSERT INTO roadmap_stages (id, major_id, stage_number, title, created_at, updated_at)
VALUES
    (1003, 'frontend', 3, '준비 중', NOW(), NOW()),
    (1002, 'frontend', 2, '화면에 움직임 더하기', NOW(), NOW()),
    (1001, 'frontend', 1, '기초 다지기', NOW(), NOW()),
    (1004, 'ios', 1, 'Swift 시작하기', NOW(), NOW());

INSERT INTO roadmap_items
    (id, stage_id, content, resource_title, resource_url, sort_order, created_at, updated_at)
VALUES
    ('fe-1-1', 1001, '두 번째 항목', NULL, NULL, 2, NOW(), NOW()),
    ('fe-1-2', 1001, '첫 번째 항목', '자료 이름', 'https://example.com/html', 1, NOW(), NOW()),
    ('fe-2-1', 1002, '버튼을 눌러 화면 바꾸기', NULL, NULL, 1, NOW(), NOW()),
    ('ios-1-1', 1004, '첫 앱 만들기', NULL, NULL, 1, NOW(), NOW());
