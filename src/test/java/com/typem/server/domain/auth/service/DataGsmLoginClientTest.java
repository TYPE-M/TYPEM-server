package com.typem.server.domain.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.typem.server.domain.auth.dto.DataGsmAccount;
import com.typem.server.domain.auth.dto.LoginClient;
import com.typem.server.global.config.AppProperties;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import team.themoment.datagsm.sdk.oauth.DataGsmOAuthClient;
import team.themoment.datagsm.sdk.oauth.exception.BadRequestException;
import team.themoment.datagsm.sdk.oauth.exception.DataGsmException;
import team.themoment.datagsm.sdk.oauth.exception.ServerErrorException;
import team.themoment.datagsm.sdk.oauth.exception.UnauthorizedException;
import team.themoment.datagsm.sdk.oauth.http.HttpClient;

/** SDK는 실제 클래스를 쓰고 HTTP 통신만 가짜로 바꾼다. */
@ExtendWith(OutputCaptureExtension.class)
class DataGsmLoginClientTest {

    private static final String TOKEN = "{\"access_token\":\"secret-token\"}";

    @Test
    @DisplayName("로그인 주소에 state와 scope를 넣고 client secret은 넣지 않는다")
    void authorizeUrl() {
        String url =
                client(() -> TOKEN, () -> "{}").createAuthorizeUrl(LoginClient.STUDENT, "my-state");

        assertThat(url)
                .contains("state=my-state")
                .contains("scope=datagsm%3Aaccount_read+datagsm%3Astudent_read")
                .doesNotContain("my-secret");
    }

    @Test
    @DisplayName("로그인을 시작한 웹에 맞는 주소로 돌아오게 하고, code를 바꿀 때도 같은 주소를 쓴다")
    void redirectUri() {
        List<String> bodies = new ArrayList<>();
        DataGsmLoginClient client =
                client(
                        () -> TOKEN,
                        () -> "{\"id\":9}",
                        body -> bodies.add(URLDecoder.decode(body, StandardCharsets.UTF_8)));

        for (LoginClient loginClient : LoginClient.values()) {
            String port = loginClient == LoginClient.ADMIN ? "3001" : "3000";
            assertThat(client.createAuthorizeUrl(loginClient, "my-state"))
                    .contains("localhost%3A" + port + "%2Fcallback");
            client.fetchAccount(loginClient, "my-code");
            assertThat(bodies.getLast()).contains("localhost:" + port + "/callback");
        }
    }

    @Test
    @DisplayName("관리자 웹 주소만 비어 있으면 관리자 웹 로그인만 502를 준다")
    void emptyAdminRedirectUri() {
        DataGsmLoginClient client =
                new DataGsmLoginClient(
                        new AppProperties.DataGsm(
                                "my-id", "my-secret", "http://localhost:3000", ""),
                        () -> DataGsmOAuthClient.builder("my-id", "my-secret").build());

        assertThat(client.createAuthorizeUrl(LoginClient.STUDENT, "my-state")).isNotBlank();
        assertThatThrownBy(() -> client.createAuthorizeUrl(LoginClient.ADMIN, "my-state"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DATAGSM_ERROR);
    }

    @Test
    @DisplayName("학생은 이름과 학년을, 선생님은 이름만 가져온다")
    void account() {
        assertThat(
                        fetch(
                                "{\"id\":7,\"isStudent\":true,"
                                        + "\"student\":{\"name\":\"김학생\",\"grade\":1}}"))
                .isEqualTo(new DataGsmAccount(7L, "김학생", 1));
        assertThat(fetch("{\"id\":8,\"isStudent\":false,\"teacher\":{\"name\":\"이선생\"}}"))
                .isEqualTo(new DataGsmAccount(8L, "이선생", null));
        assertThat(fetch("{\"id\":9}")).isEqualTo(new DataGsmAccount(9L, null, null));
    }

    @Test
    @DisplayName("code가 잘못되면 401로 구분한다")
    void invalidCode() {
        assertError(
                client(
                        () -> {
                            throw new BadRequestException("bad", "invalid_grant", "만료", "{}");
                        },
                        () -> "{}"),
                ErrorCode.INVALID_AUTH_CODE);
    }

    @Test
    @DisplayName("서버 오류, 연결 실패, client 설정 오류, 이상한 응답은 502로 구분한다")
    void dataGsmError() {
        assertDataGsmError(new ServerErrorException("error", 503, null, null, ""));
        assertDataGsmError(new DataGsmException("timeout", new IOException("timeout")));
        assertDataGsmError(new UnauthorizedException("no", "invalid_client", "실패", "{}"));
        assertDataGsmError(new BadRequestException("no", "invalid_request", "실패", "{}"));
        assertError(client(() -> "{}", () -> "{}"), ErrorCode.DATAGSM_ERROR);
        assertError(client(() -> TOKEN, () -> "{}"), ErrorCode.DATAGSM_ERROR);
        assertError(
                client(
                        () -> TOKEN,
                        () -> {
                            throw new ServerErrorException("error", 500, null, null, "");
                        }),
                ErrorCode.DATAGSM_ERROR);
    }

    @Test
    @DisplayName("설정 값이 비어 있으면 502를 준다")
    void emptyProperties() {
        DataGsmLoginClient client =
                new DataGsmLoginClient(new AppProperties.DataGsm("", "", "", ""), () -> null);

        assertError(client, ErrorCode.DATAGSM_ERROR);
    }

    @Test
    @DisplayName("오류 로그에 code, 토큰, client secret을 남기지 않는다")
    void doesNotLogSecrets(CapturedOutput output) {
        String leak = "my-code my-secret secret-token";
        assertDataGsmError(new ServerErrorException(leak, 500, "SERVER_ERROR", leak, leak));

        assertThat(output)
                .contains("SERVER_ERROR")
                .doesNotContain("my-code")
                .doesNotContain("my-secret")
                .doesNotContain("secret-token");
    }

    private static DataGsmAccount fetch(String userInfo) {
        return client(() -> TOKEN, () -> userInfo).fetchAccount(LoginClient.STUDENT, "my-code");
    }

    private static void assertDataGsmError(DataGsmException exception) {
        assertError(
                client(
                        () -> {
                            throw exception;
                        },
                        () -> "{}"),
                ErrorCode.DATAGSM_ERROR);
    }

    private static void assertError(DataGsmLoginClient client, ErrorCode errorCode) {
        assertThatThrownBy(() -> client.fetchAccount(LoginClient.STUDENT, "my-code"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(errorCode);
    }

    private static DataGsmLoginClient client(Supplier<String> token, Supplier<String> userInfo) {
        return client(token, userInfo, body -> {});
    }

    private static DataGsmLoginClient client(
            Supplier<String> token, Supplier<String> userInfo, Consumer<String> tokenRequest) {
        HttpClient http =
                new HttpClient() {
                    @Override
                    public String get(
                            String url, Map<String, String> headers, Map<String, String> query) {
                        return userInfo.get();
                    }

                    @Override
                    public String post(String url, Map<String, String> headers, String body) {
                        tokenRequest.accept(body);
                        return token.get();
                    }

                    @Override
                    public String put(String url, Map<String, String> headers, String body) {
                        throw new UnsupportedOperationException();
                    }

                    @Override
                    public void close() {}
                };
        return new DataGsmLoginClient(
                new AppProperties.DataGsm(
                        "my-id",
                        "my-secret",
                        "http://localhost:3000/callback",
                        "http://localhost:3001/callback"),
                () -> DataGsmOAuthClient.builder("my-id", "my-secret").httpClient(http).build());
    }
}
