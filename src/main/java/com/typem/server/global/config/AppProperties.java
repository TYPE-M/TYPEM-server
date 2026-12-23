package com.typem.server.global.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** application.yml의 app 아래 값. 비밀 값이 들어 있으므로 로그로 남기지 않는다. */
@Validated
@ConfigurationProperties("app")
public record AppProperties(
        @NotBlank String frontendUrl,
        @NotNull @Valid Jwt jwt,
        @NotNull DataGsm datagsm,
        @NotNull Ai ai) {

    public record Jwt(
            @NotNull @Size(min = 32, message = "JWT_SECRET은 32자 이상이어야 합니다") String secret) {}

    public record DataGsm(
            String clientId, String clientSecret, String redirectUri, String adminRedirectUri) {}

    /**
     * AI 서버(TYPEM-ai). 하나라도 비어 있으면 AI를 쓰지 않는다.
     *
     * @param key AI 서버의 AI_SERVER_KEY와 같은 값
     */
    public record Ai(String url, String key) {}
}
