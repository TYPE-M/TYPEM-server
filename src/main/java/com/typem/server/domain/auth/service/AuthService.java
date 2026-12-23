package com.typem.server.domain.auth.service;

import com.typem.server.domain.auth.dto.AuthorizeUrlResponse;
import com.typem.server.domain.auth.dto.DataGsmAccount;
import com.typem.server.domain.auth.dto.LoginResponse;
import com.typem.server.domain.user.entity.User;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.security.SecureTokens;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final DataGsmLoginClient dataGsmLoginClient;
    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final TransactionTemplate transactionTemplate;

    public AuthorizeUrlResponse createAuthorizeUrl() {
        String state = SecureTokens.generate();
        return new AuthorizeUrlResponse(dataGsmLoginClient.createAuthorizeUrl(state), state);
    }

    /** DataGSM 응답을 기다리는 동안 DB 연결을 잡지 않도록, 저장하는 부분만 트랜잭션으로 묶는다. */
    public LoginResponse login(String code) {
        DataGsmAccount account = dataGsmLoginClient.fetchAccount(code);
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
