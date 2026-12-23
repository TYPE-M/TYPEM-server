package com.typem.server.domain.user;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.config.AppProperties;
import com.typem.server.global.security.JwtProvider;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private JwtProvider jwtProvider;
    @Autowired private AppProperties appProperties;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("로그인하면 내 정보를 준다")
    void me() throws Exception {
        User user = userRepository.save(User.create(1L, "이선생", null));

        request("/users/me", jwtProvider.createAccessToken(user.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.name").value("이선생"))
                .andExpect(jsonPath("$.grade").value(nullValue()))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    @DisplayName("토큰이 없거나 틀리거나 없는 사용자의 토큰이면 401을 준다")
    void meWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        request("/users/me", "not-a-jwt").andExpect(status().isUnauthorized());
        request("/users/me", jwtProvider.createAccessToken(999_999L))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("만료된 토큰이면 공개 API는 되고 로그인이 필요한 API만 401을 준다")
    void expiredToken() throws Exception {
        User user = userRepository.save(User.create(1L, "김학생", 1));
        Clock past = Clock.offset(Clock.systemUTC(), Duration.ofMinutes(-31));
        String expired = new JwtProvider(appProperties, past).createAccessToken(user.getId());

        request("/users/me", expired)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        request("/majors", expired).andExpect(status().isOk());
    }

    @Test
    @DisplayName("관리자 권한은 토큰이 아니라 DB의 role을 따른다")
    void adminRole() throws Exception {
        User user = userRepository.saveAndFlush(User.create(1L, "김학생", 1));
        String token = jwtProvider.createAccessToken(user.getId());

        request("/admin/sample", token).andExpect(status().isForbidden());

        jdbcTemplate.update("UPDATE users SET role = 'ADMIN' WHERE id = ?", user.getId());
        entityManager.clear();
        request("/admin/sample", token).andExpect(status().isOk());
    }

    private ResultActions request(String path, String token) throws Exception {
        return mockMvc.perform(get("/api/v1" + path).header("Authorization", "Bearer " + token));
    }
}
