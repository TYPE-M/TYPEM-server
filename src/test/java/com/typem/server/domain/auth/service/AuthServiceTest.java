package com.typem.server.domain.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.typem.server.domain.auth.dto.DataGsmAccount;
import com.typem.server.domain.auth.dto.LoginClient;
import com.typem.server.domain.auth.dto.LoginResponse;
import com.typem.server.domain.auth.dto.TokenResponse;
import com.typem.server.domain.result.service.ResultService;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class AuthServiceTest {

    @Test
    @DisplayName("첫 로그인이 동시에 들어오면 먼저 만들어진 사용자로 로그인한다")
    void concurrentFirstLogin() {
        DataGsmLoginClient client = mock();
        UserRepository userRepository = mock();
        TokenService tokenService = mock();
        ResultService resultService = mock();
        User created = User.create(1L, "김학생", 1);
        given(client.fetchAccount(LoginClient.STUDENT, "code"))
                .willReturn(new DataGsmAccount(1L, "김학생", 1));
        given(userRepository.findByDatagsmAccountId(1L))
                .willReturn(Optional.empty(), Optional.of(created));
        given(userRepository.save(any())).willThrow(new DataIntegrityViolationException("중복"));
        given(tokenService.issue(created)).willReturn(new TokenResponse("access", "refresh"));
        AuthService authService =
                new AuthService(
                        client,
                        userRepository,
                        tokenService,
                        resultService,
                        new TransactionTemplate(mock(PlatformTransactionManager.class)));

        LoginResponse response = authService.login(LoginClient.STUDENT, "code", null);

        assertThat(response.accessToken()).isEqualTo("access");
        assertThat(response.user().isNew()).isFalse();
    }

    @Test
    @DisplayName("결과를 옮기지 못해도 로그인은 성공한다")
    void claimFailure() {
        DataGsmLoginClient client = mock();
        UserRepository userRepository = mock();
        TokenService tokenService = mock();
        ResultService resultService = mock();
        User user = User.create(1L, "김학생", 1);
        given(client.fetchAccount(LoginClient.STUDENT, "code"))
                .willReturn(new DataGsmAccount(1L, "김학생", 1));
        given(userRepository.findByDatagsmAccountId(1L)).willReturn(Optional.of(user));
        given(tokenService.issue(user)).willReturn(new TokenResponse("access", "refresh"));
        willThrow(new QueryTimeoutException("시간 초과"))
                .given(resultService)
                .claimResults(any(), any());
        AuthService authService =
                new AuthService(
                        client,
                        userRepository,
                        tokenService,
                        resultService,
                        new TransactionTemplate(mock(PlatformTransactionManager.class)));

        assertThat(authService.login(LoginClient.STUDENT, "code", List.of("test")).accessToken())
                .isEqualTo("access");
        verify(resultService).claimResults(any(), any());
    }
}
