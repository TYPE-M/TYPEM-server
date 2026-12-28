package com.typem.server.domain.result;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.typem.server.domain.auth.dto.DataGsmAccount;
import com.typem.server.domain.auth.dto.LoginClient;
import com.typem.server.domain.auth.service.DataGsmLoginClient;
import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.major.repository.MajorRepository;
import com.typem.server.domain.result.entity.Result;
import com.typem.server.domain.result.entity.ResultScore;
import com.typem.server.domain.result.repository.ResultRepository;
import com.typem.server.domain.test.entity.AptitudeTest;
import com.typem.server.domain.test.repository.AptitudeTestRepository;
import com.typem.server.domain.test.service.TestService;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.security.JwtProvider;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/** 내 결과 목록과 삭제, 로그인할 때 결과 옮기기를 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql({
    "classpath:db/migration/V2__insert_majors.sql",
    "classpath:db/migration/V5__insert_questions.sql"
})
class MyResultApiTest {

    private static final long ACCOUNT_ID = 1L;
    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 12, 1, 9, 0);

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtProvider jwtProvider;
    @Autowired private TestService testService;
    @Autowired private AptitudeTestRepository testRepository;
    @Autowired private ResultRepository resultRepository;
    @Autowired private MajorRepository majorRepository;
    @Autowired private UserRepository userRepository;
    @MockitoBean private DataGsmLoginClient dataGsmLoginClient;

    private User me;
    private User other;

    /** 저장한 결과와 그 검사의 id. */
    private record Saved(String testId, String resultId) {}

    @BeforeEach
    void setUp() {
        me = userRepository.save(User.create(ACCOUNT_ID, "김학생", 1));
        other = userRepository.save(User.create(ACCOUNT_ID + 1, "이학생", 1));
        given(dataGsmLoginClient.fetchAccount(LoginClient.STUDENT, "code"))
                .willReturn(new DataGsmAccount(ACCOUNT_ID, "김학생", 1));
    }

    @Test
    @DisplayName("내 결과만 최신순으로 준다")
    void myResults() throws Exception {
        Saved old = saveResult(me, 1);
        Saved newest = saveResult(me, 3);
        Saved middle = saveResult(me, 2);
        saveResult(other, 4);
        saveResult(null, 5);

        list(me).andExpect(status().isOk())
                .andExpect(
                        jsonPath(
                                "$.results[*].resultId",
                                contains(newest.resultId(), middle.resultId(), old.resultId())))
                .andExpect(jsonPath("$.results[0].length()").value(4))
                .andExpect(jsonPath("$.results[0].type").value("GENERAL"))
                .andExpect(
                        jsonPath(
                                "$.results[0].top[*].majorId",
                                contains("frontend", "backend", "devops")))
                .andExpect(jsonPath("$.results[0].top[0].name").value("프론트엔드"))
                .andExpect(jsonPath("$.results[0].top[*].fit", contains(90, 80, 70)))
                .andExpect(jsonPath("$.results[0].createdAt").value("2026-12-04T09:00:00"));
    }

    @Test
    @DisplayName("결과가 없으면 빈 배열을 준다")
    void noResults() throws Exception {
        list(me).andExpect(status().isOk()).andExpect(jsonPath("$.results", empty()));
    }

    @Test
    @DisplayName("결과가 늘어도 쿼리 수는 그대로다")
    void constantQueryCount() throws Exception {
        saveResult(me, 1);
        long one = countQueriesOfList();
        for (int day = 2; day <= 5; day++) {
            saveResult(me, day);
        }

        assertThat(countQueriesOfList()).isEqualTo(one);
    }

    @Test
    @DisplayName("로그인하지 않으면 목록과 삭제 모두 401을 준다")
    void withoutLogin() throws Exception {
        Saved mine = saveResult(me, 1);

        list(null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        remove(null, mine.resultId()).andExpect(status().isUnauthorized());
        assertThat(count("results", "id", mine.resultId())).isEqualTo(1);
    }

    @Test
    @DisplayName("추천 이유는 결과의 주인에게만 주고, 나머지 값은 누구에게나 준다")
    void reasonOnlyForOwner() throws Exception {
        Saved mine = saveResult(me, 1);
        Saved ownerless = saveResult(null, 2);

        getResult(me, mine).andExpect(jsonPath("$.reason").value("추천 이유"));

        assertWithoutReason(getResult(other, mine));
        assertWithoutReason(getResult(null, mine));
        assertWithoutReason(
                mockMvc.perform(
                        get("/api/v1/results/" + mine.resultId())
                                .header("Authorization", "Bearer wrong")));
        assertWithoutReason(getResult(me, ownerless));
        assertWithoutReason(getResult(null, ownerless));
    }

    @Test
    @DisplayName("삭제하면 검사와 답까지 지워지고, 공유 링크와 완료가 404가 된다")
    void deleteResult() throws Exception {
        Saved mine = saveResult(me, 1);
        Saved kept = saveResult(me, 2);

        remove(me, mine.resultId())
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertThat(count("result_scores", "result_id", mine.resultId())).isZero();
        assertThat(count("results", "id", mine.resultId())).isZero();
        assertThat(count("test_questions", "test_id", mine.testId())).isZero();
        assertThat(count("tests", "id", mine.testId())).isZero();
        assertNotFound(mockMvc.perform(get("/api/v1/results/" + mine.resultId())));
        mockMvc.perform(post("/api/v1/tests/" + mine.testId() + "/complete"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEST_NOT_FOUND"));
        assertNotFound(remove(me, mine.resultId()));

        assertThat(count("test_questions", "test_id", kept.testId())).isEqualTo(1);
        list(me).andExpect(jsonPath("$.results[*].resultId", contains(kept.resultId())));
    }

    @Test
    @DisplayName("없는 결과, 남의 결과, 주인 없는 결과는 똑같이 404를 주고 지우지 않는다")
    void deleteNotMine() throws Exception {
        Saved others = saveResult(other, 1);
        Saved ownerless = saveResult(null, 2);

        for (String resultId : List.of("unknown", others.resultId(), ownerless.resultId())) {
            assertNotFound(remove(me, resultId));
        }

        assertThat(count("results", "id", others.resultId())).isEqualTo(1);
        assertThat(count("results", "id", ownerless.resultId())).isEqualTo(1);
    }

    @Test
    @DisplayName("로그인하면 주인 없는 결과만 옮기고 나머지 검사는 건너뛴다")
    void claimOnLogin() throws Exception {
        Saved first = saveResult(null, 1);
        Saved second = saveResult(null, 2);
        Saved others = saveResult(other, 3);
        Saved notSent = saveResult(null, 4);
        String unfinished = testService.start().testId();

        login(
                        Arrays.asList(
                                first.testId(),
                                second.testId(),
                                others.testId(),
                                unfinished,
                                "unknown",
                                null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.id").value(me.getId()));

        assertThat(ownerOf(first)).isEqualTo(me.getId());
        assertThat(ownerOf(second)).isEqualTo(me.getId());
        assertThat(ownerOf(others)).isEqualTo(other.getId());
        assertThat(ownerOf(notSent)).isNull();
        list(me).andExpect(
                        jsonPath(
                                "$.results[*].resultId",
                                contains(second.resultId(), first.resultId())));
    }

    @Test
    @DisplayName("resultId를 보내면 옮기지 않는다")
    void claimWithResultId() throws Exception {
        Saved ownerless = saveResult(null, 1);

        login(List.of(ownerless.resultId())).andExpect(status().isOk());

        assertThat(ownerOf(ownerless)).isNull();
    }

    @Test
    @DisplayName("검사를 보내지 않거나 빈 배열이어도 로그인된다")
    void loginWithoutTests() throws Exception {
        Saved ownerless = saveResult(null, 1);

        for (String body :
                List.of(
                        "{\"code\":\"code\"}",
                        "{\"code\":\"code\",\"anonymousTestIds\":null}",
                        "{\"code\":\"code\",\"anonymousTestIds\":[]}")) {
            login(body).andExpect(status().isOk());
        }

        assertThat(ownerOf(ownerless)).isNull();
    }

    @Test
    @DisplayName("검사는 20개까지 보낼 수 있고 21개면 DataGSM을 호출하지 않고 400을 준다")
    void tooManyTests() throws Exception {
        login(Collections.nCopies(21, "test"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[0].field").value("anonymousTestIds"));
        verify(dataGsmLoginClient, never()).fetchAccount(any(), any());

        login(Collections.nCopies(20, "test")).andExpect(status().isOk());
    }

    /** 문항 하나를 낸 검사와 결과를 저장한다. 만든 시각은 기준일에서 day일 뒤다. */
    private Saved saveResult(User owner, int day) {
        String testId = testService.start().testId();
        AptitudeTest test = testRepository.findById(testId).orElseThrow();
        test.decideTrack(Track.GENERAL);
        List<ResultScore> scores = new ArrayList<>();
        for (Major major :
                majorRepository.findAllByTrackOrderBySortOrderAsc(Track.GENERAL).subList(0, 4)) {
            scores.add(new ResultScore(major, 90 - scores.size() * 10, scores.size() + 1));
        }
        String resultId = resultRepository.save(Result.create(test, scores, "추천 이유")).getId();
        entityManager.flush();
        jdbcTemplate.update(
                "UPDATE results SET user_id = ?, created_at = ? WHERE id = ?",
                owner == null ? null : owner.getId(),
                BASE_TIME.plusDays(day),
                resultId);
        entityManager.clear();
        return new Saved(testId, resultId);
    }

    private long countQueriesOfList() throws Exception {
        Statistics statistics =
                entityManager
                        .getEntityManagerFactory()
                        .unwrap(SessionFactory.class)
                        .getStatistics();
        statistics.setStatisticsEnabled(true);
        try {
            entityManager.clear();
            statistics.clear();
            list(me).andExpect(status().isOk());
            return statistics.getPrepareStatementCount();
        } finally {
            statistics.setStatisticsEnabled(false);
        }
    }

    private ResultActions list(User user) throws Exception {
        return perform(get("/api/v1/users/me/results"), user);
    }

    private ResultActions getResult(User user, Saved saved) throws Exception {
        return perform(get("/api/v1/results/" + saved.resultId()), user).andExpect(status().isOk());
    }

    private static void assertWithoutReason(ResultActions actions) throws Exception {
        actions.andExpect(status().isOk())
                .andExpect(jsonPath("$", hasKey("reason")))
                .andExpect(jsonPath("$.reason").value(nullValue()))
                .andExpect(jsonPath("$.type").value("GENERAL"))
                .andExpect(jsonPath("$.top", hasSize(3)))
                .andExpect(jsonPath("$.scores", hasSize(4)));
    }

    private ResultActions remove(User user, String resultId) throws Exception {
        ResultActions actions = perform(delete("/api/v1/users/me/results/" + resultId), user);
        entityManager.flush();
        entityManager.clear();
        return actions;
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, User user)
            throws Exception {
        if (user != null) {
            request.header(
                    "Authorization", "Bearer " + jwtProvider.createAccessToken(user.getId()));
        }
        return mockMvc.perform(request);
    }

    private ResultActions login(List<String> testIds) throws Exception {
        return login(
                "{\"code\":\"code\",\"anonymousTestIds\":%s}"
                        .formatted(objectMapper.writeValueAsString(testIds)));
    }

    private ResultActions login(String body) throws Exception {
        return mockMvc.perform(
                post("/api/v1/auth/datagsm/callback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    private static void assertNotFound(ResultActions actions) throws Exception {
        actions.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESULT_NOT_FOUND"));
    }

    private Long ownerOf(Saved saved) {
        return jdbcTemplate.queryForObject(
                "SELECT user_id FROM results WHERE id = ?", Long.class, saved.resultId());
    }

    private int count(String table, String column, String id) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM %s WHERE %s = ?".formatted(table, column), Integer.class, id);
    }
}
