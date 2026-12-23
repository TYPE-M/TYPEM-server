package com.typem.server.domain.auth.service;

import com.typem.server.domain.auth.dto.TokenResponse;
import com.typem.server.domain.auth.entity.RefreshToken;
import com.typem.server.domain.auth.repository.RefreshTokenRepository;
import com.typem.server.domain.user.entity.User;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import com.typem.server.global.security.JwtProvider;
import com.typem.server.global.security.SecureTokens;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 우리 서비스의 access, refresh 토큰을 발급하고 폐기한다. */
@Service
@RequiredArgsConstructor
@Transactional
public class TokenService {

    private static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(14);

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProvider jwtProvider;
    private final Clock clock;

    public TokenResponse issue(User user) {
        String refreshToken = SecureTokens.generate();
        refreshTokenRepository.save(
                RefreshToken.create(
                        user,
                        SecureTokens.sha256(refreshToken),
                        LocalDateTime.now(clock).plus(REFRESH_TOKEN_TTL)));
        return new TokenResponse(jwtProvider.createAccessToken(user.getId()), refreshToken);
    }

    /** 쓴 refresh 토큰은 지우고 새 토큰을 준다. */
    public TokenResponse refresh(String refreshToken) {
        String tokenHash = SecureTokens.sha256(refreshToken);
        RefreshToken saved =
                refreshTokenRepository
                        .findByTokenHash(tokenHash)
                        .filter(token -> !token.isExpired(LocalDateTime.now(clock)))
                        .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));
        if (refreshTokenRepository.deleteByTokenHash(tokenHash) == 0) {
            // 조회한 뒤 지우기 전에 다른 요청이 먼저 이 토큰을 썼다.
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        return issue(saved.getUser());
    }

    /** 본인의 토큰만 지운다. 남의 토큰이거나 없는 토큰이어도 알리지 않는다. */
    public void revoke(Long userId, String refreshToken) {
        refreshTokenRepository.deleteByTokenHashAndUserId(
                SecureTokens.sha256(refreshToken), userId);
    }
}
