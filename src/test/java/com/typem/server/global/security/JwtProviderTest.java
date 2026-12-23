package com.typem.server.global.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.typem.server.global.config.AppProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JwtProviderTest {

    private static final Instant NOW = Instant.parse("2026-12-23T00:00:00Z");
    private static final String SECRET = "test-only-secret-test-only-secret-test-only";

    @Test
    @DisplayName("access 토큰은 30분 동안만 쓸 수 있다")
    void expiration() {
        String token = provider(SECRET, NOW).createAccessToken(1L);

        Instant expiry = NOW.plus(Duration.ofMinutes(30));
        assertThat(provider(SECRET, expiry.minusSeconds(1)).parseUserId(token)).contains(1L);
        assertThat(provider(SECRET, expiry.plusSeconds(1)).parseUserId(token)).isEmpty();
    }

    @Test
    @DisplayName("다른 키로 서명했거나 형식이 틀린 토큰은 거부한다")
    void invalidToken() {
        String forged =
                provider("another-secret-another-secret-another", NOW).createAccessToken(1L);

        assertThat(provider(SECRET, NOW).parseUserId(forged)).isEmpty();
        assertThat(provider(SECRET, NOW).parseUserId("not-a-jwt")).isEmpty();
        assertThat(provider(SECRET, NOW).parseUserId("")).isEmpty();
    }

    private static JwtProvider provider(String secret, Instant now) {
        AppProperties properties =
                new AppProperties(
                        "http://localhost:3000", new AppProperties.Jwt(secret), null, null);
        return new JwtProvider(properties, Clock.fixed(now, ZoneOffset.UTC));
    }
}
