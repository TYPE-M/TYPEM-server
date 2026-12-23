package com.typem.server.domain.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * @param client 로그인을 시작한 웹. 보내지 않으면 학생용이다
 * @param anonymousTestIds 로그인 전에 한 검사. 보내지 않아도 된다
 */
public record LoginRequest(
        @NotBlank String code, LoginClient client, @Size(max = 20) List<String> anonymousTestIds) {

    public LoginRequest {
        client = client == null ? LoginClient.STUDENT : client;
    }
}
