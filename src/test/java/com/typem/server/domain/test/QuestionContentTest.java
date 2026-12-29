package com.typem.server.domain.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

/** 기본 문항을 바꾸는 마이그레이션이 의도한 문항만 바꾸는지 확인한다. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Sql({
    "classpath:db/migration/V2__insert_majors.sql",
    "classpath:db/migration/V5__insert_questions.sql"
})
class QuestionContentTest {

    private static final String TYPE_QUESTIONS = "V12__rewrite_type_questions.sql";

    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("성향 문항은 협업을 좋아하는지 묻지 않는다")
    void typeQuestionsDoNotAskAboutTeamwork() {
        migrate(TYPE_QUESTIONS);

        List<String> texts =
                jdbcTemplate.queryForList(
                        "SELECT text FROM questions WHERE major_id IS NULL", String.class);
        assertThat(texts)
                .hasSize(12)
                .doesNotHaveDuplicates()
                .noneMatch(text -> text.matches(".*(친구|함께|여럿|의견|역할|협업|혼자).*"));
    }

    @Test
    @DisplayName("관리자가 고친 문항은 덮어쓰지 않는다")
    void keepsEditedQuestion() {
        jdbcTemplate.update("UPDATE questions SET text = '고친 문항' WHERE id = 'type-general-1'");

        migrate(TYPE_QUESTIONS);

        assertThat(textOf("type-general-1")).isEqualTo("고친 문항");
        assertThat(textOf("type-general-6")).isEqualTo("나는 설명서 없이 내 마음대로 만드는 것이 재미있다.");
    }

    private void migrate(String file) {
        jdbcTemplate.execute((java.sql.Connection connection) -> {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/migration/" + file));
            return null;
        });
    }

    private String textOf(String id) {
        return jdbcTemplate.queryForObject(
                "SELECT text FROM questions WHERE id = ?", String.class, id);
    }
}
