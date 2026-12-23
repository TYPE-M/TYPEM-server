package com.typem.server.domain.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.security.JwtProvider;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** 실제 전공, 문항, 로드맵 마이그레이션 데이터로 관리자 API를 확인하는 테스트의 공통 부분. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql({
    "classpath:db/migration/V2__insert_majors.sql",
    "classpath:db/migration/V5__insert_questions.sql",
    "classpath:db/migration/V7__insert_roadmaps.sql",
    "classpath:db/migration/V9__insert_major_details.sql"
})
abstract class AdminApiTestSupport {

    @Autowired protected MockMvc mockMvc;
    @Autowired protected JdbcTemplate jdbcTemplate;
    @Autowired protected EntityManager entityManager;
    @Autowired private UserRepository userRepository;
    @Autowired private JwtProvider jwtProvider;

    protected Long studentId;
    private Long adminId;

    @BeforeEach
    void setUpUsers() {
        studentId = userRepository.saveAndFlush(User.create(1L, "김학생", 1)).getId();
        adminId = userRepository.saveAndFlush(User.create(2L, "관리자", null)).getId();
        jdbcTemplate.update("UPDATE users SET role = 'ADMIN' WHERE id = ?", adminId);
        entityManager.clear();
    }

    protected ResultActions asAdmin(HttpMethod method, String path, String body) throws Exception {
        return send(method, path, body, adminId);
    }

    protected ResultActions asStudent(HttpMethod method, String path, String body)
            throws Exception {
        return send(method, path, body, studentId);
    }

    protected void assertAdminOnly(HttpMethod method, String path, String body) throws Exception {
        send(method, path, body, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        asStudent(method, path, body)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    protected static void assertInvalidInput(ResultActions actions) throws Exception {
        actions.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    private ResultActions send(HttpMethod method, String path, String body, Long userId)
            throws Exception {
        var request = request(method, "/api/v1" + path);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        if (userId != null) {
            request.header("Authorization", "Bearer " + jwtProvider.createAccessToken(userId));
        }
        ResultActions actions = mockMvc.perform(request);
        entityManager.flush();
        entityManager.clear();
        return actions;
    }
}
