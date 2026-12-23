package com.typem.server.domain.auth.service;

import com.typem.server.domain.auth.dto.TokenResponse;
import com.typem.server.domain.auth.entity.RefreshToken;
import com.typem.server.domain.auth.repository.RefreshTokenRepository;
import com.typem.server.domain.user.entity.User;
import com.typem.server.global.security.JwtProvider;
import com.typem.server.global.security.SecureTokens;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 우리 서비스의 access, refresh 토큰을 발급한다. */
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
}
