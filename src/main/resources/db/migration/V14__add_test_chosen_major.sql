ALTER TABLE tests
    ADD COLUMN chosen_major_id VARCHAR(30) NULL COMMENT '상위 전공 점수가 비슷할 때 사용자가 고른 전공. 고르지 않았으면 NULL' AFTER type_tie,
    ADD CONSTRAINT fk_tests_chosen_major FOREIGN KEY (chosen_major_id) REFERENCES majors (id);
