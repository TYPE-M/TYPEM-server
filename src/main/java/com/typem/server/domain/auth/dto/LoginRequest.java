package com.typem.server.domain.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/** anonymousTestIds는 로그인 전에 한 검사다. 보내지 않아도 된다. */
public record LoginRequest(@NotBlank String code, @Size(max = 20) List<String> anonymousTestIds) {}
