package com.typem.server.domain.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.security.JwtProvider;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** 실제 전공, 기본 문항 마이그레이션 데이터로 검사 전체 흐름을 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql({
    "classpath:db/migration/V2__insert_majors.sql",
    "classpath:db/migration/V5__insert_questions.sql"
})
class TestApiTest {

    private static final ToIntFunction<Asked> GENERAL = asked -> asked.isGeneral() ? 5 : 1;
    private static final ToIntFunction<Asked> SKILL = asked -> asked.isGeneral() ? 1 : 5;
    private static final ToIntFunction<Asked> NEUTRAL = asked -> 3;

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private UserRepository userRepository;
    @Autowired private JwtProvider jwtProvider;
    @Autowired private EntityManager entityManager;

    /** 낸 문항. 세부 문항이 아니면 majorId가 null이다. */
    private record Asked(long id, String track, String majorId) {
        boolean isGeneral() {
            return track.equals("GENERAL");
        }
    }

    @Test
    @DisplayName("검사를 시작하면 첫 성향 문항을 준다")
    void start() throws Exception {
        mockMvc.perform(post("/api/v1/tests"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$.testId").isString())
                .andExpect(jsonPath("$.phase").value("TYPE"))
                .andExpect(jsonPath("$.progress.length()").value(2))
                .andExpect(jsonPath("$.progress.answered").value(0))
                .andExpect(jsonPath("$.progress.total").value(12))
                .andExpect(jsonPath("$.question.id").isNumber())
                .andExpect(jsonPath("$.question.text").isString())
                .andExpect(jsonPath("$.question.source").value("BANK"));
    }

    @Test
    @DisplayName("일반 전공 검사: 1위가 뚜렷하면 12문항에서 끝나고 결과를 준다")
    void generalFlow() throws Exception {
        String testId = startTest();
        answerAll(testId, GENERAL, 11);
        answerNext(testId, GENERAL)
                .andExpect(jsonPath("$.phase").value("MAJOR"))
                .andExpect(jsonPath("$.progress.length()").value(3))
                .andExpect(jsonPath("$.progress.answered").value(0))
                .andExpect(jsonPath("$.progress.min").value(12))
                .andExpect(jsonPath("$.progress.max").value(20))
                .andExpect(jsonPath("$.question.id").isNumber())
                .andExpect(jsonPath("$.typeResult.type").value("GENERAL"))
                .andExpect(jsonPath("$.typeResult.tie").value(false))
                .andExpect(jsonPath("$.finished").value(false));

        List<String> askedMajors = answerUntilFinished(testId, onlyMajor("backend"));

        assertThat(askedMajors)
                .containsExactly(
                        "frontend",
                        "backend",
                        "devops",
                        "ios",
                        "uiux",
                        "game",
                        "flutter",
                        "ai",
                        "iot",
                        "backend",
                        "frontend",
                        "devops");
        String resultId =
                read(
                        complete(testId, null)
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.length()").value(6))
                                .andExpect(jsonPath("$.type").value("GENERAL"))
                                .andExpect(
                                        jsonPath(
                                                "$.top[*].majorId",
                                                contains("backend", "frontend", "devops")))
                                .andExpect(jsonPath("$.top[0].name").value("백엔드"))
                                .andExpect(jsonPath("$.top[*].fit", contains(100, 0, 0)))
                                .andExpect(jsonPath("$.scores", hasSize(3)))
                                .andExpect(jsonPath("$.reason", containsString("백엔드")))
                                .andExpect(
                                        jsonPath(
                                                "$.reason",
                                                containsString("많은 정보를 찾기 쉽게 분류하고 정리하는 것이 좋다"))),
                        "$.resultId");
        assertThat(resultId).isNotEqualTo(testId);
    }

    @Test
    @DisplayName("기능반 검사: 차이가 없으면 20문항까지 간다")
    void skillFlow() throws Exception {
        String testId = startTest();
        answerAll(testId, SKILL, 12);

        List<String> askedMajors = answerUntilFinished(testId, NEUTRAL);

        assertThat(askedMajors).hasSize(20);
        assertThat(askedMajors.subList(0, 5))
                .containsExactly("security", "mobile-app", "robotics", "network", "cloud");
        complete(testId, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("SKILL"))
                .andExpect(
                        jsonPath(
                                "$.top[*].majorId", contains("security", "mobile-app", "robotics")))
                .andExpect(jsonPath("$.scores[*].fit", contains(50, 50, 50, 50, 50)))
                .andExpect(jsonPath("$.reason", containsString("뚜렷하게 끌린 분야는 없었지만")));
    }

    @Test
    @DisplayName("일반 전공도 차이가 없으면 20문항에서 끝난다")
    void generalUntilMax() throws Exception {
        String testId = startTest();
        answerAll(testId, GENERAL, 12);

        assertThat(answerUntilFinished(testId, NEUTRAL)).hasSize(20);
        complete(testId, null).andExpect(status().isOk()).andExpect(jsonPath("$.top", hasSize(3)));
    }

    @Test
    @DisplayName("상위 전공 점수가 비슷하면 후보를 주고, 고른 전공을 1위로 올려 차이를 벌린다")
    void chooseMajor() throws Exception {
        String testId = closeTest();
        state(testId)
                .andExpect(jsonPath("$.finished").value(true))
                .andExpect(
                        jsonPath(
                                "$.majorChoice.candidates[*].majorId",
                                contains("security", "mobile-app", "robotics")))
                .andExpect(jsonPath("$.majorChoice.candidates[0].name").isString())
                .andExpect(jsonPath("$.majorChoice.chosen").value(nullValue()));

        chooseMajor(testId, "network")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MAJOR_CHOICE_NOT_ALLOWED"));
        // 결과가 나오기 전에는 다시 고를 수 있다.
        for (String majorId : List.of("mobile-app", "robotics", "robotics")) {
            chooseMajor(testId, majorId)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.finished").value(true))
                    .andExpect(jsonPath("$.majorChoice.chosen").value(majorId));
        }

        complete(testId, null)
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath(
                                "$.top[*].majorId", contains("robotics", "security", "mobile-app")))
                .andExpect(jsonPath("$.scores[*].fit", contains(60, 40, 40, 40, 40)))
                .andExpect(jsonPath("$.reason", containsString("직접 고른 전공은")));

        state(testId).andExpect(jsonPath("$.majorChoice").value(nullValue()));
        chooseMajor(testId, "robotics").andExpect(status().isOk());
        chooseMajor(testId, "security")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEST_ALREADY_COMPLETED"));
    }

    @Test
    @DisplayName("전공을 고른 뒤 답을 바꾸면 고른 전공을 지운다")
    void changeAnswerAfterChoice() throws Exception {
        String testId = closeTest();
        chooseMajor(testId, "robotics").andExpect(status().isOk());
        long security =
                jdbcTemplate.queryForObject(
                        "SELECT MIN(id) FROM test_questions WHERE test_id = ? AND major_id = 'security'",
                        Long.class,
                        testId);

        // 같은 답을 다시 보내면 그대로 둔다.
        answer(testId, security, 3).andExpect(jsonPath("$.majorChoice.chosen").value("robotics"));
        answer(testId, security, 4)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.majorChoice.candidates", hasSize(3)))
                .andExpect(jsonPath("$.majorChoice.chosen").value(nullValue()));
    }

    @Test
    @DisplayName("1위가 뚜렷하거나 끝나지 않은 검사는 후보가 없고 전공을 고를 수 없다")
    void noMajorChoice() throws Exception {
        for (String testId : List.of(startTest(), finishedTest())) {
            state(testId).andExpect(jsonPath("$.majorChoice").value(nullValue()));
            chooseMajor(testId, "backend")
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("MAJOR_CHOICE_NOT_ALLOWED"));
        }
    }

    @Test
    @DisplayName("성향이 동점이면 사용자가 고른 타입으로 진행한다")
    void tie() throws Exception {
        String testId = startTest();
        choose(testId, "GENERAL")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TYPE_CHOICE_NOT_ALLOWED"));

        answerAll(testId, NEUTRAL, 11);
        answerNext(testId, NEUTRAL)
                .andExpect(jsonPath("$.phase").value("TYPE"))
                .andExpect(jsonPath("$.progress.answered").value(12))
                .andExpect(jsonPath("$.question").value(nullValue()))
                .andExpect(jsonPath("$.typeResult.type").value(nullValue()))
                .andExpect(jsonPath("$.typeResult.tie").value(true))
                .andExpect(jsonPath("$.finished").value(false));

        // 같은 선택을 다시 보내도 문항이 더 생기지 않는다.
        for (int i = 0; i < 2; i++) {
            choose(testId, "SKILL")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.phase").value("MAJOR"))
                    .andExpect(jsonPath("$.question.id").isNumber())
                    .andExpect(jsonPath("$.typeResult.type").value("SKILL"))
                    .andExpect(jsonPath("$.typeResult.tie").value(true));
        }
        assertThat(countQuestions(testId)).isEqualTo(13);
        choose(testId, "GENERAL").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("동점일 때 성향 답을 바꾸면 다시 계산해 넘어간다")
    void changeAnswerOnTie() throws Exception {
        String testId = startTest();
        long first = askedIn(testId).id();
        answerAll(testId, NEUTRAL, 12);

        answer(testId, first, 5)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("MAJOR"))
                .andExpect(jsonPath("$.typeResult.type").value("GENERAL"))
                .andExpect(jsonPath("$.typeResult.tie").value(false));
    }

    @Test
    @DisplayName("이미 답한 문항을 다시 보내면 답만 바뀐다")
    void changeAnswer() throws Exception {
        String testId = startTest();
        long first = askedIn(testId).id();
        answer(testId, first, 1).andExpect(jsonPath("$.progress.answered").value(1));
        long second = askedIn(testId).id();

        answer(testId, first, 5)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progress.answered").value(1))
                .andExpect(jsonPath("$.question.id").value(second));

        entityManager.flush();
        assertThat(
                        jdbcTemplate.queryForObject(
                                "SELECT answer FROM test_questions WHERE id = ?",
                                Integer.class,
                                first))
                .isEqualTo(5);
    }

    @Test
    @DisplayName("세부 검사가 시작되면 성향 답을 바꿀 수 없다")
    void typeAnswerLocked() throws Exception {
        String testId = startTest();
        long first = askedIn(testId).id();
        answerAll(testId, GENERAL, 12);

        answer(testId, first, 2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TYPE_ANSWER_LOCKED"));
        // 같은 답을 다시 보낸 요청은 막지 않는다.
        answer(testId, first, 5)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("MAJOR"));
    }

    @Test
    @DisplayName("끝난 검사의 답을 바꿔 차이가 줄면 이어서 진행하고, 결과가 나오면 바꿀 수 없다")
    void changeAnswerAfterFinished() throws Exception {
        String testId = startTest();
        answerAll(testId, GENERAL, 12);
        answerUntilFinished(testId, onlyMajor("backend"));
        long backend =
                jdbcTemplate.queryForObject(
                        "SELECT MIN(id) FROM test_questions WHERE test_id = ? AND major_id = 'backend'",
                        Long.class,
                        testId);

        answer(testId, backend, 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finished").value(true));
        complete(testId, null).andExpect(jsonPath("$.top[0].fit").value(50));

        answer(testId, backend, 5)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEST_ALREADY_COMPLETED"));
        answer(testId, backend, 1).andExpect(status().isOk());
    }

    @Test
    @DisplayName("끝난 검사의 답을 바꿔 종료 조건이 깨지면 다음 문항을 준다")
    void reopen() throws Exception {
        String testId = startTest();
        answerAll(testId, GENERAL, 12);
        answerUntilFinished(testId, onlyMajor("backend"));
        for (Long id :
                jdbcTemplate.queryForList(
                        "SELECT id FROM test_questions WHERE test_id = ? AND major_id = 'backend'",
                        Long.class,
                        testId)) {
            answer(testId, id, 1).andExpect(status().isOk());
        }

        state(testId)
                .andExpect(jsonPath("$.finished").value(false))
                .andExpect(jsonPath("$.progress.answered").value(12))
                .andExpect(jsonPath("$.question.id").isNumber());
        complete(testId, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEST_NOT_FINISHED"));
    }

    @Test
    @DisplayName("이어하기는 단계마다 현재 상태를 준다")
    void resume() throws Exception {
        String testId = startTest();
        answerAll(testId, GENERAL, 3);
        long pending = askedIn(testId).id();
        state(testId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.testId").value(testId))
                .andExpect(jsonPath("$.phase").value("TYPE"))
                .andExpect(jsonPath("$.progress.answered").value(3))
                .andExpect(jsonPath("$.question.id").value(pending))
                .andExpect(jsonPath("$.typeResult").value(nullValue()))
                .andExpect(jsonPath("$.finished").value(false));

        answerAll(testId, GENERAL, 9);
        answerUntilFinished(testId, onlyMajor("ai"));
        state(testId)
                .andExpect(jsonPath("$.phase").value("MAJOR"))
                .andExpect(jsonPath("$.question").value(nullValue()))
                .andExpect(jsonPath("$.typeResult.type").value("GENERAL"))
                .andExpect(jsonPath("$.finished").value(true));
    }

    @Test
    @DisplayName("끝나지 않은 검사는 완료할 수 없다")
    void completeNotFinished() throws Exception {
        complete(startTest(), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEST_NOT_FINISHED"));
    }

    @Test
    @DisplayName("비로그인 결과는 주인이 없고, 다시 완료해도 같은 결과를 준다")
    void completeTwiceWithoutLogin() throws Exception {
        String testId = finishedTest();

        String first = body(complete(testId, null));
        entityManager.flush();
        entityManager.clear();

        assertThat(body(complete(testId, null))).isEqualTo(first);
        String resultId = JsonPath.read(first, "$.resultId");
        assertThat(ownerOf(resultId)).isNull();
        // 공유 링크로는 추천 이유만 빼고 같은 내용을 준다. testId와 사용자 정보는 없다.
        String shared = body(mockMvc.perform(get("/api/v1/results/" + resultId)));
        String reason = JsonPath.read(first, "$.reason");
        assertThat(shared)
                .isEqualTo(first.replace("\"" + reason + "\"", "null"))
                .doesNotContain(testId);
    }

    @Test
    @DisplayName("로그인했으면 결과를 연결하고, 이미 주인이 있으면 바꾸지 않는다")
    void completeWithLogin() throws Exception {
        User owner = userRepository.save(User.create(1L, "김학생", 1));
        User other = userRepository.save(User.create(2L, "이학생", 1));
        String testId = finishedTest();

        String resultId = read(complete(testId, owner), "$.resultId");
        assertThat(ownerOf(resultId)).isEqualTo(owner.getId());

        complete(testId, other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultId").value(resultId));
        complete(testId, null).andExpect(status().isOk());
        assertThat(ownerOf(resultId)).isEqualTo(owner.getId());
    }

    @Test
    @DisplayName("주인 없는 결과를 로그인하고 다시 완료하면 그 사용자에게 연결한다")
    void claimWithoutOwner() throws Exception {
        User user = userRepository.save(User.create(1L, "김학생", 1));
        String testId = finishedTest();
        String resultId = read(complete(testId, null), "$.resultId");

        complete(testId, user).andExpect(jsonPath("$.resultId").value(resultId));

        assertThat(ownerOf(resultId)).isEqualTo(user.getId());
    }

    @Test
    @DisplayName("다른 검사의 문항이거나 없는 문항이면 400을 준다")
    void questionNotInTest() throws Exception {
        String testId = startTest();
        long otherQuestion = askedIn(startTest()).id();

        for (long questionId : new long[] {otherQuestion, 999_999L}) {
            answer(testId, questionId, 3)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("QUESTION_NOT_IN_TEST"));
        }
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"questionId\": 1}",
                "{\"answer\": 3}",
                "{\"questionId\": 1, \"answer\": 0}",
                "{\"questionId\": 1, \"answer\": 6}",
                "{\"questionId\": 1, \"answer\": 3, \"chosenType\": \"GENERAL\"}",
                "{\"chosenType\": \"WRONG\"}",
                "{\"questionId\": 1, \"answer\": 3, \"chosenMajor\": \"backend\"}",
                "{\"chosenType\": \"GENERAL\", \"chosenMajor\": \"backend\"}"
            })
    @DisplayName("요청 값이 잘못되면 400을 준다")
    void invalidRequest(String body) throws Exception {
        send(startTest(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    @DisplayName("없는 검사와 결과는 404를 준다")
    void notFound() throws Exception {
        for (String id : List.of("00000000-0000-0000-0000-000000000000", "wrong")) {
            state(id)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("TEST_NOT_FOUND"));
            answer(id, 1, 3).andExpect(jsonPath("$.code").value("TEST_NOT_FOUND"));
            complete(id, null).andExpect(jsonPath("$.code").value("TEST_NOT_FOUND"));
            mockMvc.perform(get("/api/v1/results/" + id))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("RESULT_NOT_FOUND"));
        }
    }

    private static ToIntFunction<Asked> onlyMajor(String majorId) {
        return asked -> majorId.equals(asked.majorId()) ? 5 : 1;
    }

    private String startTest() throws Exception {
        return read(mockMvc.perform(post("/api/v1/tests")), "$.testId");
    }

    private String finishedTest() throws Exception {
        String testId = startTest();
        answerAll(testId, GENERAL, 12);
        answerUntilFinished(testId, onlyMajor("backend"));
        return testId;
    }

    /** 기능반 전공 점수가 모두 같게 끝난 검사. */
    private String closeTest() throws Exception {
        String testId = startTest();
        answerAll(testId, SKILL, 12);
        answerUntilFinished(testId, NEUTRAL);
        return testId;
    }

    private void answerAll(String testId, ToIntFunction<Asked> answers, int count)
            throws Exception {
        for (int i = 0; i < count; i++) {
            answerNext(testId, answers).andExpect(status().isOk());
        }
    }

    /** 끝날 때까지 답하고, 물어본 전공을 순서대로 준다. */
    private List<String> answerUntilFinished(String testId, ToIntFunction<Asked> answers)
            throws Exception {
        List<String> majors = new ArrayList<>();
        boolean finished = false;
        while (!finished) {
            Asked asked = askedIn(testId);
            majors.add(asked.majorId());
            finished = read(answer(testId, asked.id(), answers.applyAsInt(asked)), "$.finished");
        }
        return majors;
    }

    private ResultActions answerNext(String testId, ToIntFunction<Asked> answers) throws Exception {
        Asked asked = askedIn(testId);
        return answer(testId, asked.id(), answers.applyAsInt(asked));
    }

    /** 지금 풀 차례인 문항. */
    private Asked askedIn(String testId) throws Exception {
        long id = ((Number) read(state(testId), "$.question.id")).longValue();
        Map<String, Object> row =
                jdbcTemplate.queryForMap(
                        "SELECT track, major_id FROM test_questions WHERE id = ?", id);
        return new Asked(id, (String) row.get("track"), (String) row.get("major_id"));
    }

    private int countQuestions(String testId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM test_questions WHERE test_id = ?", Integer.class, testId);
    }

    private Long ownerOf(String resultId) {
        entityManager.flush();
        return jdbcTemplate.queryForObject(
                "SELECT user_id FROM results WHERE id = ?", Long.class, resultId);
    }

    private ResultActions state(String testId) throws Exception {
        return mockMvc.perform(get("/api/v1/tests/" + testId));
    }

    private ResultActions answer(String testId, long questionId, int answer) throws Exception {
        return send(testId, "{\"questionId\": %d, \"answer\": %d}".formatted(questionId, answer));
    }

    private ResultActions choose(String testId, String type) throws Exception {
        return send(testId, "{\"chosenType\": \"%s\"}".formatted(type));
    }

    private ResultActions chooseMajor(String testId, String majorId) throws Exception {
        return send(testId, "{\"chosenMajor\": \"%s\"}".formatted(majorId));
    }

    private ResultActions send(String testId, String body) throws Exception {
        return mockMvc.perform(
                post("/api/v1/tests/" + testId + "/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    private ResultActions complete(String testId, User user) throws Exception {
        var request = post("/api/v1/tests/" + testId + "/complete");
        if (user != null) {
            request.header(
                    "Authorization", "Bearer " + jwtProvider.createAccessToken(user.getId()));
        }
        return mockMvc.perform(request);
    }

    private static String body(ResultActions actions) throws Exception {
        return actions.andReturn()
                .getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    private static <T> T read(ResultActions actions, String path) throws Exception {
        return JsonPath.read(body(actions), path);
    }
}
