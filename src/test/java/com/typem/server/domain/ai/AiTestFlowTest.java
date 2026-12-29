package com.typem.server.domain.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.typem.server.domain.ai.dto.AiQuestionRequest;
import com.typem.server.domain.ai.dto.AiReasonRequest;
import com.typem.server.domain.ai.service.AiClient;
import com.typem.server.domain.test.dto.AnswerRequest;
import com.typem.server.domain.test.dto.TestState;
import com.typem.server.domain.test.service.TestProgressService;
import com.typem.server.domain.test.service.TestService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** AI 서버를 가짜로 바꿔 검사 전체 흐름을 확인한다. 트랜잭션을 나눠 확인하므로 @Transactional을 쓰지 않는다. */
@SpringBootTest
@ActiveProfiles("test")
@Sql({
    "classpath:db/migration/V2__insert_majors.sql",
    "classpath:db/migration/V5__insert_questions.sql"
})
@Sql(scripts = "/sql/clean-tests.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class AiTestFlowTest {

    private static final int GENERAL_MAJORS = 9;

    @MockitoBean private AiClient aiClient;
    @Autowired private TestProgressService progressService;
    @Autowired private TestService testService;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<AiQuestionRequest> questionRequests = new ArrayList<>();
    private final List<AiReasonRequest> reasonRequests = new ArrayList<>();
    private boolean calledInTransaction;
    private Set<String> likedMajors = Set.of("backend");

    @BeforeEach
    void setUp() {
        given(aiClient.isEnabled()).willReturn(true);
        given(aiClient.writeQuestion(any()))
                .willAnswer(call -> {
                    calledInTransaction |=
                            TransactionSynchronizationManager.isActualTransactionActive();
                    questionRequests.add(call.getArgument(0));
                    return Optional.of("나는 AI 문항 %d이 좋다.".formatted(questionRequests.size()));
                });
        given(aiClient.writeReason(any()))
                .willAnswer(call -> {
                    calledInTransaction |=
                            TransactionSynchronizationManager.isActualTransactionActive();
                    reasonRequests.add(call.getArgument(0));
                    return Optional.of("AI 추천 이유예요.");
                });
    }

    @Test
    @DisplayName("전공마다 첫 문항은 기본 문항, 두 번째부터 AI 문항이고 추천 이유도 AI가 쓴다")
    void flow() {
        String testId = finishTest();

        List<Map<String, Object>> majorQuestions = majorQuestions(testId);
        assertThat(majorQuestions.subList(0, GENERAL_MAJORS))
                .allMatch(row -> row.get("source").equals("BANK"));
        assertThat(majorQuestions.subList(GENERAL_MAJORS, majorQuestions.size()))
                .isNotEmpty()
                .allMatch(row -> row.get("source").equals("AI") && row.get("question_id") == null);
        assertThat(questionRequests).hasSize(majorQuestions.size() - GENERAL_MAJORS);

        AiQuestionRequest first = questionRequests.getFirst();
        assertThat(first.major().id()).isEqualTo("backend");
        assertThat(first.rivalMajor()).isNull();
        assertThat(first.answers()).hasSize(12 + GENERAL_MAJORS);
        assertThat(first.answers().getFirst().majorName()).isNull();
        assertThat(first.askedTexts()).hasSize(12 + GENERAL_MAJORS);

        assertThat(progressService.complete(testId, null).reason()).isEqualTo("AI 추천 이유예요.");
        assertThat(reasonRequests).hasSize(1);
        assertThat(reasonRequests.getFirst().major().id()).isEqualTo("backend");
        assertThat(calledInTransaction).isFalse();

        // 이미 결과가 있으면 AI를 다시 부르지 않는다.
        assertThat(progressService.complete(testId, null).reason()).isEqualTo("AI 추천 이유예요.");
        assertThat(reasonRequests).hasSize(1);
    }

    @Test
    @DisplayName("프론트엔드와 UI/UX 점수가 비슷하면 서로를 비교할 전공으로 보내고 두 전공에 집중한다")
    void rivalMajor() {
        likedMajors = Set.of("frontend", "uiux");

        finishTest();

        // 세 번째 전공의 점수를 만드는 문항을 빼면 모두 두 전공을 구분하는 문항이다.
        List<AiQuestionRequest> compared =
                questionRequests.stream().filter(ai -> ai.rivalMajor() != null).toList();
        assertThat(questionRequests).hasSize(20 - GENERAL_MAJORS);
        assertThat(compared)
                .hasSizeGreaterThanOrEqualTo(questionRequests.size() - 1)
                .filteredOn(ai -> likedMajors.contains(ai.major().id()))
                .hasSize(questionRequests.size() - 1)
                .allMatch(ai ->
                        likedMajors.contains(ai.rivalMajor().id())
                                && !ai.rivalMajor().id().equals(ai.major().id()));
    }

    @Test
    @DisplayName("직접 고른 전공이 있으면 그 전공의 추천 이유를 AI에 맡긴다")
    void reasonOfChosenMajor() {
        likedMajors = Set.of("frontend", "uiux");
        String testId = finishTest();
        String second = testService.getTest(testId).majorChoice().candidates().getLast().majorId();

        progressService.answer(testId, new AnswerRequest(null, null, null, second));

        assertThat(progressService.complete(testId, null).reason()).isEqualTo("AI 추천 이유예요.");
        assertThat(reasonRequests.getFirst().major().id()).isEqualTo(second);
    }

    @Test
    @DisplayName("AI가 실패하면 기본 문항과 기본 문구로 끝까지 진행한다")
    void fallback() {
        given(aiClient.writeQuestion(any())).willReturn(Optional.empty());
        given(aiClient.writeReason(any())).willReturn(Optional.empty());

        String testId = finishTest();

        assertThat(majorQuestions(testId)).allMatch(row -> row.get("source").equals("BANK"));
        assertThat(progressService.complete(testId, null).reason()).contains("높은 점수를 줬어요");
    }

    @Test
    @DisplayName("AI를 쓰지 않는 설정이면 부르지 않는다")
    void disabled() {
        given(aiClient.isEnabled()).willReturn(false);

        String testId = finishTest();
        progressService.complete(testId, null);

        verify(aiClient, never()).writeQuestion(any());
        verify(aiClient, never()).writeReason(any());
    }

    @Test
    @DisplayName("AI를 기다리는 동안 다른 답이 바뀌면 만들어 둔 문항을 버린다")
    void answerChangedWhileWaiting() {
        String testId = startMajorPhase();
        for (int i = 0; i < GENERAL_MAJORS - 1; i++) {
            answerPending(testId);
        }
        Long changed =
                jdbcTemplate.queryForObject(
                        "SELECT id FROM test_questions WHERE test_id = ? AND question_number = 13",
                        Long.class,
                        testId);
        given(aiClient.writeQuestion(any()))
                .willAnswer(call -> {
                    testService.answer(testId, new AnswerRequest(changed, 2, null, null));
                    return Optional.of("나는 늦게 도착한 문항이 좋다.");
                });

        answerPending(testId);

        assertThat(majorQuestions(testId))
                .hasSize(GENERAL_MAJORS + 1)
                .allMatch(row -> row.get("source").equals("BANK"));
    }

    @Test
    @DisplayName("같은 답을 다시 보내거나 이미 낸 문항이 남아 있으면 AI를 부르지 않는다")
    void doesNotCallWhenNothingToAsk() {
        String testId = startMajorPhase();
        for (int i = 0; i < GENERAL_MAJORS; i++) {
            answerPending(testId);
        }
        assertThat(questionRequests).hasSize(1);
        Long first =
                jdbcTemplate.queryForObject(
                        "SELECT id FROM test_questions WHERE test_id = ? AND question_number = 13",
                        Long.class,
                        testId);

        progressService.answer(testId, new AnswerRequest(first, 1, null, null));
        progressService.answer(testId, new AnswerRequest(first, 2, null, null));

        assertThat(questionRequests).hasSize(1);
    }

    private String startMajorPhase() {
        String testId = testService.start().testId();
        for (int i = 0; i < 12; i++) {
            answerPending(testId);
        }
        return testId;
    }

    private String finishTest() {
        String testId = startMajorPhase();
        while (!testService.getTest(testId).finished()) {
            answerPending(testId);
        }
        return testId;
    }

    /** 일반 성향 문항과 좋아하는 전공(기본은 백엔드) 문항에만 5점을 준다. */
    private void answerPending(String testId) {
        TestState state = testService.getTest(testId);
        Long id = state.question().id();
        Map<String, Object> row =
                jdbcTemplate.queryForMap(
                        "SELECT track, major_id FROM test_questions WHERE id = ?", id);
        boolean like =
                row.get("major_id") == null
                        ? row.get("track").equals("GENERAL")
                        : likedMajors.contains((String) row.get("major_id"));
        progressService.answer(testId, new AnswerRequest(id, like ? 5 : 1, null, null));
    }

    private List<Map<String, Object>> majorQuestions(String testId) {
        return jdbcTemplate.queryForList(
                "SELECT source, question_id, major_id, text FROM test_questions"
                        + " WHERE test_id = ? AND major_id IS NOT NULL ORDER BY question_number",
                testId);
    }
}
