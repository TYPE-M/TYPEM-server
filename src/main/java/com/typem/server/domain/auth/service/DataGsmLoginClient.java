package com.typem.server.domain.auth.service;

import com.typem.server.domain.auth.dto.DataGsmAccount;
import com.typem.server.domain.auth.dto.LoginClient;
import com.typem.server.global.config.AppProperties;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import team.themoment.datagsm.sdk.oauth.DataGsmOAuthClient;
import team.themoment.datagsm.sdk.oauth.exception.DataGsmException;
import team.themoment.datagsm.sdk.oauth.model.TokenResponse;
import team.themoment.datagsm.sdk.oauth.model.UserInfo;

/**
 * DataGSM OAuth SDK를 감싼 클래스. SDK는 여기서만 쓴다.
 *
 * <p>SDK 예외 메시지에는 응답 본문이 들어 있을 수 있어서 로그에는 상태 코드와 에러 코드만 남긴다.
 */
@Slf4j
@Component
public class DataGsmLoginClient {

    private static final List<String> SCOPES =
            List.of("datagsm:account_read", "datagsm:student_read");

    /** code가 없거나 만료됐거나 이미 쓰였을 때 DataGSM이 주는 에러 코드 */
    private static final String INVALID_GRANT = "invalid_grant";

    private final AppProperties.DataGsm properties;
    private final Supplier<DataGsmOAuthClient> clientFactory;
    private DataGsmOAuthClient client;

    @Autowired
    public DataGsmLoginClient(AppProperties appProperties) {
        this(
                appProperties.datagsm(),
                () ->
                        DataGsmOAuthClient.builder(
                                        appProperties.datagsm().clientId(),
                                        appProperties.datagsm().clientSecret())
                                .build());
    }

    DataGsmLoginClient(
            AppProperties.DataGsm properties, Supplier<DataGsmOAuthClient> clientFactory) {
        this.properties = properties;
        this.clientFactory = clientFactory;
    }

    public String createAuthorizeUrl(LoginClient loginClient, String state) {
        return client().createAuthorizationUrl(redirectUri(loginClient))
                .state(state)
                .scopes(SCOPES)
                .build();
    }

    /** code로 DataGSM 계정 정보를 가져온다. code가 잘못됐으면 401, 그 밖의 문제는 502로 던진다. */
    public DataGsmAccount fetchAccount(LoginClient loginClient, String code) {
        DataGsmOAuthClient oauthClient = client();
        String accessToken = exchangeCode(oauthClient, code, redirectUri(loginClient));
        try {
            UserInfo userInfo = oauthClient.getUserInfo(accessToken);
            if (userInfo == null || userInfo.getId() == null) {
                log.warn("DataGSM 사용자 정보 응답에 계정 id가 없습니다.");
                throw new BusinessException(ErrorCode.DATAGSM_ERROR);
            }
            return toAccount(userInfo);
        } catch (DataGsmException e) {
            throw dataGsmError("사용자 정보 조회", e);
        }
    }

    private String exchangeCode(DataGsmOAuthClient oauthClient, String code, String redirectUri) {
        try {
            TokenResponse token = oauthClient.exchangeCodeForToken(code, redirectUri);
            if (token == null || !StringUtils.hasText(token.getAccessToken())) {
                log.warn("DataGSM 토큰 응답에 access 토큰이 없습니다.");
                throw new BusinessException(ErrorCode.DATAGSM_ERROR);
            }
            return token.getAccessToken();
        } catch (DataGsmException e) {
            if (INVALID_GRANT.equals(e.getErrorCode())) {
                throw new BusinessException(ErrorCode.INVALID_AUTH_CODE);
            }
            throw dataGsmError("토큰 발급", e);
        }
    }

    private static DataGsmAccount toAccount(UserInfo userInfo) {
        if (userInfo.getStudent() != null) {
            return new DataGsmAccount(
                    userInfo.getId(),
                    userInfo.getStudent().getName(),
                    userInfo.getStudent().getGrade());
        }
        String name = userInfo.getTeacher() == null ? null : userInfo.getTeacher().getName();
        return new DataGsmAccount(userInfo.getId(), name, null);
    }

    private static BusinessException dataGsmError(String step, DataGsmException e) {
        log.warn(
                "DataGSM {} 실패: status={}, error={}, cause={}",
                step,
                e.getStatusCode(),
                e.getErrorCode(),
                e.getCause() == null ? null : e.getCause().getClass().getSimpleName());
        return new BusinessException(ErrorCode.DATAGSM_ERROR);
    }

    /** 로그인 주소를 만들 때와 code를 바꿀 때 같은 주소를 써야 한다. */
    private String redirectUri(LoginClient loginClient) {
        boolean admin = loginClient == LoginClient.ADMIN;
        String redirectUri = admin ? properties.adminRedirectUri() : properties.redirectUri();
        if (!StringUtils.hasText(redirectUri)) {
            log.error(
                    "{} 값이 비어 있습니다.",
                    admin ? "DATAGSM_ADMIN_REDIRECT_URI" : "DATAGSM_REDIRECT_URI");
            throw new BusinessException(ErrorCode.DATAGSM_ERROR);
        }
        return redirectUri;
    }

    /** 설정 값이 비어 있어도 서버는 켜지도록 처음 쓸 때 만든다. */
    private synchronized DataGsmOAuthClient client() {
        if (client == null) {
            if (!StringUtils.hasText(properties.clientId())
                    || !StringUtils.hasText(properties.clientSecret())) {
                log.error("DATAGSM_CLIENT_ID, DATAGSM_CLIENT_SECRET 중 빈 값이 있습니다.");
                throw new BusinessException(ErrorCode.DATAGSM_ERROR);
            }
            client = clientFactory.get();
        }
        return client;
    }

    @PreDestroy
    synchronized void close() {
        if (client != null) {
            client.close();
        }
    }
}
