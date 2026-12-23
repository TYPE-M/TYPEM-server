package com.typem.server.domain.roadmap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.security.JwtProvider;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** 실제 전공, 로드맵 마이그레이션 데이터로 체크 API를 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql({
    "classpath:db/migration/V2__insert_majors.sql",
    "classpath:db/migration/V7__insert_roadmaps.sql"
})
class MyRoadmapApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;
    @Autowired private UserRepository userRepository;
    @Autowired private JwtProvider jwtProvider;

    private User me;
    private User other;

    @BeforeEach
    void setUp() {
        me = userRepository.save(User.create(1L, "김학생", 1));
        other = userRepository.save(User.create(2L, "이학생", 1));
    }

    @Test
    @DisplayName("체크하고 해제하면 개수가 바뀐다")
    void checkAndUncheck() throws Exception {
        check(me, "backend", "be-1-1", true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$.majorId").value("backend"))
                .andExpect(jsonPath("$.doneCount").value(1))
                .andExpect(jsonPath("$.totalCount").value(24));
        check(me, "backend", "be-1-2", true).andExpect(jsonPath("$.doneCount").value(2));

        check(me, "backend", "be-1-1", false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.doneCount").value(1));
        progress(me, "backend").andExpect(jsonPath("$.checkedItemIds", contains("be-1-2")));
    }

    @Test
    @DisplayName("같은 요청을 여러 번 보내도 결과가 같다")
    void repeat() throws Exception {
        for (int i = 0; i < 2; i++) {
            check(me, "backend", "be-1-1", true)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.doneCount").value(1));
        }
        assertThat(countChecks()).isEqualTo(1);

        for (int i = 0; i < 2; i++) {
            check(me, "backend", "be-1-1", false)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.doneCount").value(0));
        }
        assertThat(countChecks()).isZero();
    }

    @Test
    @DisplayName("진행 상황은 체크한 항목을 로드맵 순서대로 준다")
    void progress() throws Exception {
        for (String itemId : List.of("be-2-1", "be-1-3", "be-6-4", "be-1-1")) {
            check(me, "backend", itemId, true).andExpect(status().isOk());
        }
        check(me, "frontend", "fe-1-1", true).andExpect(status().isOk());

        progress(me, "backend")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$.majorId").value("backend"))
                .andExpect(jsonPath("$.doneCount").value(4))
                .andExpect(jsonPath("$.totalCount").value(24))
                .andExpect(
                        jsonPath(
                                "$.checkedItemIds",
                                contains("be-1-1", "be-1-3", "be-2-1", "be-6-4")));
    }

    @Test
    @DisplayName("체크한 게 없으면 진행 상황은 0과 빈 배열, 목록은 빈 배열이다")
    void nothingChecked() throws Exception {
        progress(me, "backend")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.doneCount").value(0))
                .andExpect(jsonPath("$.totalCount").value(24))
                .andExpect(jsonPath("$.checkedItemIds", empty()));
        list(me).andExpect(status().isOk()).andExpect(jsonPath("$.roadmaps", empty()));
    }

    @Test
    @DisplayName("목록은 가장 최근에 체크한 전공부터 준다")
    void listOrder() throws Exception {
        checkAt("backend", "be-1-1", 1);
        checkAt("frontend", "fe-1-1", 2);
        checkAt("security", "sec-1-1", 3);
        checkAt("backend", "be-1-2", 4);

        list(me).andExpect(status().isOk())
                .andExpect(
                        jsonPath(
                                "$.roadmaps[*].majorId",
                                contains("backend", "security", "frontend")))
                .andExpect(jsonPath("$.roadmaps[0].length()").value(4))
                .andExpect(jsonPath("$.roadmaps[0].name").value("백엔드"))
                .andExpect(jsonPath("$.roadmaps[*].doneCount", contains(2, 1, 1)))
                .andExpect(jsonPath("$.roadmaps[*].totalCount", contains(24, 24, 24)));

        // 다시 체크해도 처음 체크한 시각이 그대로라 순서가 바뀌지 않는다.
        check(me, "frontend", "fe-1-1", true).andExpect(status().isOk());
        list(me).andExpect(
                        jsonPath(
                                "$.roadmaps[*].majorId",
                                contains("backend", "security", "frontend")));

        // 모두 해제한 전공은 빠지고, 남은 체크로 순서를 정한다.
        check(me, "security", "sec-1-1", false).andExpect(status().isOk());
        check(me, "backend", "be-1-2", false).andExpect(status().isOk());
        list(me).andExpect(jsonPath("$.roadmaps[*].majorId", contains("frontend", "backend")));
    }

    @Test
    @DisplayName("다른 사용자의 체크와 섞이지 않는다")
    void separateUsers() throws Exception {
        check(me, "backend", "be-1-1", true).andExpect(status().isOk());
        check(other, "backend", "be-1-1", true).andExpect(jsonPath("$.doneCount").value(1));
        check(other, "backend", "be-1-2", true).andExpect(jsonPath("$.doneCount").value(2));
        check(other, "ai", "ai-1-1", true).andExpect(status().isOk());

        progress(me, "backend").andExpect(jsonPath("$.checkedItemIds", contains("be-1-1")));
        list(me).andExpect(jsonPath("$.roadmaps[*].majorId", contains("backend")))
                .andExpect(jsonPath("$.roadmaps[0].doneCount").value(1));

        check(me, "backend", "be-1-1", false).andExpect(status().isOk());
        progress(other, "backend").andExpect(jsonPath("$.doneCount").value(2));
    }

    @Test
    @DisplayName("없는 전공은 MAJOR_NOT_FOUND, 없거나 다른 전공의 항목은 ROADMAP_ITEM_NOT_FOUND")
    void notFound() throws Exception {
        assertNotFound(progress(me, "unknown"), "MAJOR_NOT_FOUND");
        assertNotFound(check(me, "unknown", "be-1-1", true), "MAJOR_NOT_FOUND");
        for (boolean done : new boolean[] {true, false}) {
            assertNotFound(check(me, "backend", "be-9-9", done), "ROADMAP_ITEM_NOT_FOUND");
            assertNotFound(check(me, "backend", "fe-1-1", done), "ROADMAP_ITEM_NOT_FOUND");
        }
        assertThat(countChecks()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"done\":null}", "{\"done\":\"wrong\"}"})
    @DisplayName("done이 없거나 잘못되면 400을 준다")
    void invalidDone(String body) throws Exception {
        send(me, "backend", "be-1-1", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    @DisplayName("로그인하지 않으면 모두 401을 준다")
    void withoutLogin() throws Exception {
        for (ResultActions actions :
                List.of(
                        list(null),
                        progress(null, "backend"),
                        check(null, "backend", "be-1-1", true))) {
            actions.andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Test
    @DisplayName("체크한 전공과 항목이 늘어도 쿼리 수는 그대로다")
    void constantQueryCount() throws Exception {
        check(me, "backend", "be-1-1", true).andExpect(status().isOk());
        long listQueries = countQueries("/users/me/roadmaps");
        long progressQueries = countQueries("/users/me/roadmaps/backend/progress");
        for (String prefix : List.of("be-2-", "be-3-")) {
            for (int number = 1; number <= 4; number++) {
                check(me, "backend", prefix + number, true).andExpect(status().isOk());
            }
        }
        check(me, "frontend", "fe-1-1", true).andExpect(status().isOk());
        check(me, "ai", "ai-1-1", true).andExpect(status().isOk());

        assertThat(countQueries("/users/me/roadmaps")).isEqualTo(listQueries);
        assertThat(countQueries("/users/me/roadmaps/backend/progress")).isEqualTo(progressQueries);
    }

    private long countQueries(String path) throws Exception {
        Statistics statistics =
                entityManager
                        .getEntityManagerFactory()
                        .unwrap(SessionFactory.class)
                        .getStatistics();
        entityManager.flush();
        entityManager.clear();
        statistics.setStatisticsEnabled(true);
        try {
            statistics.clear();
            perform(get("/api/v1" + path), me).andExpect(status().isOk());
            return statistics.getPrepareStatementCount();
        } finally {
            statistics.setStatisticsEnabled(false);
        }
    }

    /** 체크한 시각을 정해 체크한다. */
    private void checkAt(String majorId, String itemId, int day) throws Exception {
        check(me, majorId, itemId, true).andExpect(status().isOk());
        entityManager.flush();
        jdbcTemplate.update(
                "UPDATE roadmap_checks SET created_at = ? WHERE item_id = ?",
                LocalDateTime.of(2026, 12, day, 9, 0),
                itemId);
        entityManager.clear();
    }

    private int countChecks() {
        entityManager.flush();
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM roadmap_checks", Integer.class);
    }

    private ResultActions list(User user) throws Exception {
        return perform(get("/api/v1/users/me/roadmaps"), user);
    }

    private ResultActions progress(User user, String majorId) throws Exception {
        return perform(get("/api/v1/users/me/roadmaps/" + majorId + "/progress"), user);
    }

    private ResultActions check(User user, String majorId, String itemId, boolean done)
            throws Exception {
        return send(user, majorId, itemId, "{\"done\":" + done + "}");
    }

    private ResultActions send(User user, String majorId, String itemId, String body)
            throws Exception {
        return perform(
                put("/api/v1/users/me/roadmaps/" + majorId + "/items/" + itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body),
                user);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, User user)
            throws Exception {
        if (user != null) {
            request.header(
                    "Authorization", "Bearer " + jwtProvider.createAccessToken(user.getId()));
        }
        return mockMvc.perform(request);
    }

    private static void assertNotFound(ResultActions actions, String code) throws Exception {
        actions.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(code));
    }
}
