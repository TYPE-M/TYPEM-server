package com.typem.server.domain.roadmap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.security.JwtProvider;
import jakarta.persistence.EntityManager;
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
    @DisplayName("없는 전공은 MAJOR_NOT_FOUND, 없거나 다른 전공의 항목은 ROADMAP_ITEM_NOT_FOUND")
    void notFound() throws Exception {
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
    @DisplayName("로그인하지 않으면 401을 준다")
    void withoutLogin() throws Exception {
        check(null, "backend", "be-1-1", true)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private int countChecks() {
        entityManager.flush();
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM roadmap_checks", Integer.class);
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
