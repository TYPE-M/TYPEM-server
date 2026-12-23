package com.typem.server.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.typem.server.domain.auth.dto.DataGsmAccount;
import com.typem.server.domain.auth.dto.LoginClient;
import com.typem.server.domain.auth.entity.RefreshToken;
import com.typem.server.domain.auth.repository.RefreshTokenRepository;
import com.typem.server.domain.auth.service.DataGsmLoginClient;
import com.typem.server.domain.user.entity.Role;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import com.typem.server.global.security.SecureTokens;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthApiTest {

    private static final long ACCOUNT_ID = 100L;

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @MockitoBean private DataGsmLoginClient dataGsmLoginClient;

    @Test
    @DisplayName("로그인 주소를 줄 때마다 state가 새로 만들어진다")
    void authorizeUrl() throws Exception {
        given(dataGsmLoginClient.createAuthorizeUrl(eq(LoginClient.STUDENT), anyString()))
                .willAnswer(call -> "https://datagsm.example/?state=" + call.getArgument(1));

        String first = body(getAuthorizeUrl());
        String second = body(getAuthorizeUrl());

        String state = JsonPath.read(first, "$.state");
        assertThat(state).hasSizeGreaterThanOrEqualTo(43);
        assertThat(JsonPath.<String>read(first, "$.url")).endsWith("state=" + state);
        assertThat(JsonPath.<String>read(second, "$.state")).isNotEqualTo(state);
    }

    @Test
    @DisplayName("client가 ADMIN이면 로그인 주소를 만들 때와 로그인할 때 모두 관리자 웹으로 처리한다")
    void adminClient() throws Exception {
        given(dataGsmLoginClient.createAuthorizeUrl(eq(LoginClient.ADMIN), anyString()))
                .willReturn("https://datagsm.example/admin");
        given(dataGsmLoginClient.fetchAccount(LoginClient.ADMIN, "code"))
                .willReturn(new DataGsmAccount(ACCOUNT_ID, "김학생", 1));

        mockMvc.perform(get("/api/v1/auth/datagsm/authorize-url").param("client", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://datagsm.example/admin"));
        send("/auth/datagsm/callback", "{\"code\":\"code\",\"client\":\"ADMIN\"}", null)
                .andExpect(status().isOk());

        // 관리자 웹으로 로그인해도 권한은 생기지 않는다.
        User user = userRepository.findByDatagsmAccountId(ACCOUNT_ID).orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.USER);
    }

    @Test
    @DisplayName("client가 잘못된 값이면 400을 준다")
    void invalidClient() throws Exception {
        mockMvc.perform(get("/api/v1/auth/datagsm/authorize-url").param("client", "WRONG"))
                .andExpect(status().isBadRequest());
        send("/auth/datagsm/callback", "{\"code\":\"code\",\"client\":\"WRONG\"}", null)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("처음 로그인하면 USER 권한의 사용자를 만든다")
    void firstLogin() throws Exception {
        givenAccount("김학생", 1);

        login().andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.name").value("김학생"))
                .andExpect(jsonPath("$.user.grade").value(1))
                .andExpect(jsonPath("$.user.isNew").value(true));

        User user = userRepository.findByDatagsmAccountId(ACCOUNT_ID).orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.USER);
    }

    @Test
    @DisplayName("다시 로그인하면 사용자를 새로 만들지 않고 이름과 학년을 바꾼다")
    void loginAgain() throws Exception {
        givenAccount("김학생", 1);
        int id = JsonPath.read(body(login()), "$.user.id");
        givenAccount("김개명", 2);

        login().andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(id))
                .andExpect(jsonPath("$.user.name").value("김개명"))
                .andExpect(jsonPath("$.user.grade").value(2))
                .andExpect(jsonPath("$.user.isNew").value(false));
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("학생 정보가 없는 계정도 로그인되고 grade는 null이다")
    void loginWithoutStudent() throws Exception {
        givenAccount(null, null);

        login().andExpect(status().isOk())
                .andExpect(jsonPath("$.user.name").value(nullValue()))
                .andExpect(jsonPath("$.user.grade").value(nullValue()));
    }

    @Test
    @DisplayName("code가 잘못되면 401, DataGSM 장애면 502를 준다")
    void loginFailure() throws Exception {
        given(dataGsmLoginClient.fetchAccount(LoginClient.STUDENT, "code"))
                .willThrow(
                        new BusinessException(ErrorCode.INVALID_AUTH_CODE),
                        new BusinessException(ErrorCode.DATAGSM_ERROR));
        login().andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_AUTH_CODE"));

        login().andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("DATAGSM_ERROR"));

        assertThat(userRepository.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/auth/datagsm/callback", "/auth/refresh"})
    @DisplayName("필수 값이 없으면 400을 준다")
    void blankRequest(String path) throws Exception {
        send(path, "{}", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    @DisplayName("refresh 토큰은 해시로 저장한다")
    void refreshTokenIsHashed() throws Exception {
        givenAccount("김학생", 1);
        String refreshToken = JsonPath.read(body(login()), "$.refreshToken");

        RefreshToken saved = refreshTokenRepository.findAll().getFirst();
        assertThat(saved.getTokenHash())
                .isEqualTo(SecureTokens.sha256(refreshToken))
                .isNotEqualTo(refreshToken);
        assertThat(saved.getExpiresAt())
                .isBetween(
                        LocalDateTime.now().plusDays(14).minusMinutes(1),
                        LocalDateTime.now().plusDays(14));
    }

    @Test
    @DisplayName("refresh하면 새 토큰을 주고 예전 토큰은 못 쓴다")
    void refresh() throws Exception {
        givenAccount("김학생", 1);
        String oldToken = JsonPath.read(body(login()), "$.refreshToken");

        String refreshed = body(refresh(oldToken).andExpect(status().isOk()));
        String newToken = JsonPath.read(refreshed, "$.refreshToken");
        String accessToken = JsonPath.read(refreshed, "$.accessToken");

        assertThat(newToken).isNotEqualTo(oldToken);
        assertInvalidRefreshToken(oldToken);
        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
        refresh(newToken).andExpect(status().isOk());
    }

    @Test
    @DisplayName("만료됐거나 없는 refresh 토큰이면 401을 준다")
    void expiredRefreshToken() throws Exception {
        User user = userRepository.save(User.create(ACCOUNT_ID, "김학생", 1));
        refreshTokenRepository.save(
                RefreshToken.create(
                        user, SecureTokens.sha256("expired"), LocalDateTime.now().minusSeconds(1)));

        assertInvalidRefreshToken("expired");
        assertInvalidRefreshToken("unknown");
    }

    @Test
    @DisplayName("로그아웃하면 그 refresh 토큰은 못 쓴다")
    void logout() throws Exception {
        givenAccount("김학생", 1);
        String tokens = body(login());
        String refreshToken = JsonPath.read(tokens, "$.refreshToken");

        logout(refreshToken, JsonPath.read(tokens, "$.accessToken"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertInvalidRefreshToken(refreshToken);
    }

    @Test
    @DisplayName("다른 사용자의 refresh 토큰은 폐기되지 않는다")
    void logoutWithOthersToken() throws Exception {
        givenAccount("김학생", 1);
        String victimToken = JsonPath.read(body(login()), "$.refreshToken");
        given(dataGsmLoginClient.fetchAccount(LoginClient.STUDENT, "code"))
                .willReturn(new DataGsmAccount(ACCOUNT_ID + 1, "다른 학생", 1));
        String accessToken = JsonPath.read(body(login()), "$.accessToken");

        logout(victimToken, accessToken).andExpect(status().isNoContent());

        refresh(victimToken).andExpect(status().isOk());
    }

    private void givenAccount(String name, Integer grade) {
        given(dataGsmLoginClient.fetchAccount(LoginClient.STUDENT, "code"))
                .willReturn(new DataGsmAccount(ACCOUNT_ID, name, grade));
    }

    private ResultActions getAuthorizeUrl() throws Exception {
        return mockMvc.perform(get("/api/v1/auth/datagsm/authorize-url"))
                .andExpect(status().isOk());
    }

    private ResultActions login() throws Exception {
        return send("/auth/datagsm/callback", "{\"code\":\"code\"}", null);
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return send("/auth/refresh", "{\"refreshToken\":\"" + refreshToken + "\"}", null);
    }

    private ResultActions logout(String refreshToken, String accessToken) throws Exception {
        return send("/auth/logout", "{\"refreshToken\":\"" + refreshToken + "\"}", accessToken);
    }

    private void assertInvalidRefreshToken(String refreshToken) throws Exception {
        refresh(refreshToken)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    private ResultActions send(String path, String json, String accessToken) throws Exception {
        var request = post("/api/v1" + path).contentType(MediaType.APPLICATION_JSON).content(json);
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        return mockMvc.perform(request);
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
