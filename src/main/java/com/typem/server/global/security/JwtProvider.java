package com.typem.server.global.security;

import com.typem.server.global.config.AppProperties;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

/** access 토큰을 만들고 검증한다. 권한은 토큰에 넣지 않고 요청마다 DB에서 읽는다. */
@Component
public class JwtProvider {

    private static final Duration ACCESS_TOKEN_TTL = Duration.ofMinutes(30);

    private final SecretKey key;
    private final Clock clock;

    public JwtProvider(AppProperties appProperties, Clock clock) {
        this.key =
                Keys.hmacShaKeyFor(appProperties.jwt().secret().getBytes(StandardCharsets.UTF_8));
        this.clock = clock;
    }

    public String createAccessToken(Long userId) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(userId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ACCESS_TOKEN_TTL)))
                .signWith(key)
                .compact();
    }

    /** 만료됐거나 올바르지 않은 토큰이면 빈 값을 준다. */
    public Optional<Long> parseUserId(String accessToken) {
        try {
            String subject =
                    Jwts.parser()
                            .verifyWith(key)
                            .clock(() -> Date.from(clock.instant()))
                            .build()
                            .parseSignedClaims(accessToken)
                            .getPayload()
                            .getSubject();
            return Optional.of(Long.valueOf(subject));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
