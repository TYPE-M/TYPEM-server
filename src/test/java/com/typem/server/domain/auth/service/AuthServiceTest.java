package com.typem.server.domain.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.typem.server.domain.auth.dto.DataGsmAccount;
import com.typem.server.domain.auth.dto.LoginResponse;
import com.typem.server.domain.auth.dto.TokenResponse;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class AuthServiceTest {

    @Test
    @DisplayName("첫 로그인이 동시에 들어오면 먼저 만들어진 사용자로 로그인한다")
    void concurrentFirstLogin() {
        DataGsmLoginClient client = mock();
        UserRepository userRepository = mock();
        TokenService tokenService = mock();
        User created = User.create(1L, "김학생", 1);
        given(client.fetchAccount("code")).willReturn(new DataGsmAccount(1L, "김학생", 1));
        given(userRepository.findByDatagsmAccountId(1L))
                .willReturn(Optional.empty(), Optional.of(created));
        given(userRepository.save(any())).willThrow(new DataIntegrityViolationException("중복"));
        given(tokenService.issue(created)).willReturn(new TokenResponse("access", "refresh"));
        AuthService authService =
                new AuthService(
                        client,
                        userRepository,
                        tokenService,
                        new TransactionTemplate(mock(PlatformTransactionManager.class)));

        LoginResponse response = authService.login("code");

        assertThat(response.accessToken()).isEqualTo("access");
        assertThat(response.user().isNew()).isFalse();
    }
}
