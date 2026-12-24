ALTER TABLE questions
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'TRUE면 관리자가 삭제한 문항. 이미 낸 검사가 참조해서 행은 남긴다' AFTER active;
