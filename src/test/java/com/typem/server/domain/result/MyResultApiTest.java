package com.typem.server.domain.result;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** 내 결과 목록을 확인한다. */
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
    @Autowired private JwtProvider jwtProvider;
    @Autowired private TestService testService;
    @Autowired private AptitudeTestRepository testRepository;
    @Autowired private ResultRepository resultRepository;
    @Autowired private MajorRepository majorRepository;
    @Autowired private UserRepository userRepository;

    private User me;
    private User other;

    /** 저장한 결과와 그 검사의 id. */
    private record Saved(String testId, String resultId) {}

    @BeforeEach
    void setUp() {
        me = userRepository.save(User.create(ACCOUNT_ID, "김학생", 1));
        other = userRepository.save(User.create(ACCOUNT_ID + 1, "이학생", 1));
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
    @DisplayName("로그인하지 않으면 401을 준다")
    void withoutLogin() throws Exception {
        list(null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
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

    private ResultActions perform(MockHttpServletRequestBuilder request, User user)
            throws Exception {
        if (user != null) {
            request.header(
                    "Authorization", "Bearer " + jwtProvider.createAccessToken(user.getId()));
        }
        return mockMvc.perform(request);
    }
}
