package com.typem.server.domain.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.test.dto.AnswerRequest;
import com.typem.server.domain.test.dto.TestState;
import com.typem.server.domain.test.service.TestService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

class AdminQuestionApiTest extends AdminApiTestSupport {

    private static final String PATH = "/admin/questions";

    @Autowired private TestService testService;

    @Test
    @DisplayName("문항 API는 관리자만 쓸 수 있다")
    void adminOnly() throws Exception {
        assertAdminOnly(GET, PATH, null);
        assertAdminOnly(POST, PATH, "{\"majorId\":\"backend\",\"text\":\"문항\"}");
        assertAdminOnly(PATCH, PATH + "/backend-1", "{\"text\":\"문항\"}");
    }

    @Test
    @DisplayName("문항을 조건으로 거른다")
    void search() throws Exception {
        deactivate("backend-3").andExpect(status().isOk());

        asAdmin(GET, PATH, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions", hasSize(59)))
                .andExpect(jsonPath("$.questions[0].length()").value(6))
                .andExpect(jsonPath("$.questions[0].questionId").value("type-general-1"))
                .andExpect(jsonPath("$.questions[0].majorId").value(nullValue()))
                .andExpect(jsonPath("$.questions[12].questionId").value("frontend-1"));
        asAdmin(GET, PATH + "?track=SKILL", null)
                .andExpect(jsonPath("$.questions", hasSize(26)))
                .andExpect(jsonPath("$.questions[*].track", everyItem(is("SKILL"))));
        asAdmin(GET, PATH + "?majorId=backend", null)
                .andExpect(
                        jsonPath(
                                "$.questions[*].questionId",
                                contains("backend-1", "backend-2", "backend-3")));
        asAdmin(GET, PATH + "?active=false", null)
                .andExpect(jsonPath("$.questions[*].questionId", contains("backend-3")));
        asAdmin(GET, PATH + "?track=GENERAL&majorId=backend&active=true", null)
                .andExpect(
                        jsonPath("$.questions[*].questionId", contains("backend-1", "backend-2")));
        asAdmin(GET, PATH + "?majorId=unknown", null).andExpect(jsonPath("$.questions", empty()));
        assertInvalidInput(asAdmin(GET, PATH + "?track=WRONG", null));
        assertInvalidInput(asAdmin(GET, PATH + "?active=wrong", null));
    }

    @Test
    @DisplayName("문항을 추가하면 그 전공의 맨 뒤에 활성 문항으로 들어간다")
    void create() throws Exception {
        create("security", "새 문항")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questionId").value("security-5"))
                .andExpect(jsonPath("$.track").value("SKILL"))
                .andExpect(jsonPath("$.majorId").value("security"))
                .andExpect(jsonPath("$.text").value("새 문항"))
                .andExpect(jsonPath("$.sortOrder").value(5))
                .andExpect(jsonPath("$.active").value(true));
        // 마지막 문항을 꺼도 번호를 다시 쓰지 않는다.
        deactivate("security-5").andExpect(status().isOk());
        create("security", "또 새 문항").andExpect(jsonPath("$.questionId").value("security-6"));

        create("unknown", "문항")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MAJOR_NOT_FOUND"));
    }

    @Test
    @DisplayName("추가할 때 전공이나 문장이 없거나 문장이 255자를 넘으면 400을 준다")
    void invalidCreate() throws Exception {
        assertInvalidInput(asAdmin(POST, PATH, "{\"text\":\"문항\"}"));
        assertInvalidInput(asAdmin(POST, PATH, "{\"majorId\":\"backend\"}"));
        assertInvalidInput(create("backend", " "));
        assertInvalidInput(create("backend", "가".repeat(256)));
        create("backend", "가".repeat(255)).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("보낸 값만 바꾼다")
    void update() throws Exception {
        update("backend-1", "{\"text\":\"고친 문항\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("고친 문항"))
                .andExpect(jsonPath("$.active").value(true));
        deactivate("backend-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("고친 문항"))
                .andExpect(jsonPath("$.active").value(false));
        update("backend-1", "{\"text\":\"또 고친 문항\",\"active\":true}")
                .andExpect(jsonPath("$.text").value("또 고친 문항"))
                .andExpect(jsonPath("$.active").value(true));

        update("unknown", "{\"text\":\"문항\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUESTION_NOT_FOUND"));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"text\":null,\"active\":null}",
                "{\"text\":\"\"}",
                "{\"text\":\"  \"}",
                "{\"active\":\"wrong\"}"
            })
    @DisplayName("바꿀 값이 없거나 잘못되면 400을 준다")
    void invalidUpdate(String body) throws Exception {
        assertInvalidInput(update("backend-1", body));
    }

    @Test
    @DisplayName("문장이 255자를 넘으면 400을 준다")
    void tooLongText() throws Exception {
        assertInvalidInput(update("backend-1", "{\"text\":\"" + "가".repeat(256) + "\"}"));
    }

    @Test
    @DisplayName("성향 문항은 문장만 고칠 수 있다")
    void typeQuestion() throws Exception {
        update("type-general-1", "{\"text\":\"고친 문항\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("고친 문항"));

        update("type-general-1", "{\"text\":\"바뀌면 안 됨\",\"active\":false}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TYPE_QUESTION_LOCKED"));
        assertThat(textOf("type-general-1")).isEqualTo("고친 문항");
    }

    @Test
    @DisplayName("타입의 활성 세부 문항이 20개보다 적어지면 409를 준다")
    void notEnoughInTrack() throws Exception {
        assertNotEnough(deactivate("security-1"));

        create("cloud", "새 문항").andExpect(status().isCreated());
        deactivate("security-1").andExpect(status().isOk());
        // 이미 꺼진 문항을 다시 꺼도 에러가 아니다.
        deactivate("security-1").andExpect(status().isOk());
        assertNotEnough(deactivate("security-2"));
    }

    @Test
    @DisplayName("전공의 활성 문항이 2개보다 적어지면 409를 준다")
    void notEnoughInMajor() throws Exception {
        deactivate("backend-1").andExpect(status().isOk());
        assertNotEnough(deactivate("backend-2"));
    }

    @Test
    @DisplayName("비활성 문항은 새 검사에 내지 않는다")
    void inactiveQuestionIsNotAsked() throws Exception {
        List<String> inactive = List.of("frontend-1", "backend-1", "ai-2", "iot-3");
        for (String questionId : inactive) {
            deactivate(questionId).andExpect(status().isOk());
        }
        String testId = testService.start().testId();

        answerUntil(testId, 32);

        assertThat(testService.getTest(testId).finished()).isTrue();
        assertThat(askedQuestions(testId))
                .hasSize(32)
                .contains("frontend-2", "backend-2")
                .doesNotContainAnyElementsOf(inactive);
    }

    @Test
    @DisplayName("진행 중인 검사는 낸 문항이 꺼지거나 고쳐져도 그대로 끝까지 이어진다")
    void runningTestContinues() throws Exception {
        String testId = testService.start().testId();
        answerUntil(testId, 13);
        // frontend-1은 답했고 backend-1은 풀 차례다.
        TestState before = testService.getTest(testId);
        assertThat(askedQuestions(testId)).endsWith("frontend-1", "backend-1");

        update("backend-1", "{\"text\":\"고친 문항\"}").andExpect(status().isOk());
        for (String questionId :
                List.of(
                        "frontend-1",
                        "backend-1",
                        "devops-1",
                        "ios-1",
                        "uiux-1",
                        "game-1",
                        "flutter-1")) {
            deactivate(questionId).andExpect(status().isOk());
        }

        assertThat(testService.getTest(testId)).isEqualTo(before);
        answerUntil(testId, 32);
        assertThat(testService.getTest(testId).finished()).isTrue();
        assertThat(askedQuestions(testId)).contains("frontend-1", "backend-1", "devops-2");
    }

    /** 일반 전공으로 정해지고 세부 검사는 20문항까지 가도록, 답한 문항이 count개가 될 때까지 답한다. */
    private void answerUntil(String testId, int count) {
        int answered = askedQuestions(testId).size() - 1;
        for (; answered < count; answered++) {
            Long id = testService.getTest(testId).question().id();
            Track track =
                    Track.valueOf(
                            jdbcTemplate.queryForObject(
                                    "SELECT track FROM test_questions WHERE id = ?",
                                    String.class,
                                    id));
            testService.answer(testId, new AnswerRequest(id, track == Track.GENERAL ? 5 : 1, null));
            entityManager.flush();
            entityManager.clear();
        }
    }

    private List<String> askedQuestions(String testId) {
        entityManager.flush();
        return jdbcTemplate.queryForList(
                "SELECT question_id FROM test_questions WHERE test_id = ? ORDER BY question_number",
                String.class,
                testId);
    }

    private String textOf(String questionId) {
        return jdbcTemplate.queryForObject(
                "SELECT text FROM questions WHERE id = ?", String.class, questionId);
    }

    private ResultActions create(String majorId, String text) throws Exception {
        return asAdmin(POST, PATH, "{\"majorId\":\"%s\",\"text\":\"%s\"}".formatted(majorId, text));
    }

    private ResultActions update(String questionId, String body) throws Exception {
        return asAdmin(PATCH, PATH + "/" + questionId, body);
    }

    private ResultActions deactivate(String questionId) throws Exception {
        return update(questionId, "{\"active\":false}");
    }

    private static void assertNotEnough(ResultActions actions) throws Exception {
        actions.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_ENOUGH_QUESTIONS"));
    }
}
