package com.typem.server.domain.auth.service;

import com.typem.server.domain.auth.dto.AuthorizeUrlResponse;
import com.typem.server.domain.auth.dto.DataGsmAccount;
import com.typem.server.domain.auth.dto.LoginClient;
import com.typem.server.domain.auth.dto.LoginResponse;
import com.typem.server.domain.result.service.ResultService;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.security.SecureTokens;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final DataGsmLoginClient dataGsmLoginClient;
    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final ResultService resultService;
    private final TransactionTemplate transactionTemplate;

    public AuthorizeUrlResponse createAuthorizeUrl(LoginClient client) {
        String state = SecureTokens.generate();
        return new AuthorizeUrlResponse(
                dataGsmLoginClient.createAuthorizeUrl(client, state), state);
    }

    /**
     * DataGSM 응답을 기다리는 동안 DB 연결을 잡지 않도록, 저장하는 부분만 트랜잭션으로 묶는다.
     *
     * @param anonymousTestIds 로그인 전에 한 검사. 없으면 null
     */
    public LoginResponse login(LoginClient client, String code, List<String> anonymousTestIds) {
        DataGsmAccount account = dataGsmLoginClient.fetchAccount(client, code);
        LoginResponse response = saveLoginWithRetry(account);
        if (anonymousTestIds != null) {
            claimResults(response.user().id(), anonymousTestIds);
        }
        return response;
    }

    /** 로그인은 이미 저장됐으므로, 결과를 옮기지 못해도 로그인은 성공으로 끝낸다. */
    private void claimResults(Long userId, List<String> anonymousTestIds) {
        try {
            resultService.claimResults(userId, anonymousTestIds);
        } catch (RuntimeException e) {
            log.error("로그인 전 검사 결과를 옮기지 못했다", e);
        }
    }

    private LoginResponse saveLoginWithRetry(DataGsmAccount account) {
        try {
            return saveLogin(account);
        } catch (DataIntegrityViolationException e) {
            // 같은 계정의 첫 로그인이 동시에 들어와 다른 요청이 먼저 사용자를 만들었다.
            return saveLogin(account);
        }
    }

    private LoginResponse saveLogin(DataGsmAccount account) {
        return transactionTemplate.execute(status -> {
            Optional<User> existing = userRepository.findByDatagsmAccountId(account.id());
            existing.ifPresent(user -> user.updateProfile(account.name(), account.grade()));
            User user =
                    existing.orElseGet(() ->
                            userRepository.save(
                                    User.create(account.id(), account.name(), account.grade())));
            return LoginResponse.of(tokenService.issue(user), user, existing.isEmpty());
        });
    }
}
