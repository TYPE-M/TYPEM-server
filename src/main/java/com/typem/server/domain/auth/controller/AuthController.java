package com.typem.server.domain.auth.controller;

import com.typem.server.domain.auth.dto.AuthorizeUrlResponse;
import com.typem.server.domain.auth.dto.LoginRequest;
import com.typem.server.domain.auth.dto.LoginResponse;
import com.typem.server.domain.auth.dto.RefreshTokenRequest;
import com.typem.server.domain.auth.dto.TokenResponse;
import com.typem.server.domain.auth.service.AuthService;
import com.typem.server.domain.auth.service.TokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "인증")
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final TokenService tokenService;

    @Operation(
            summary = "DataGSM 로그인 주소 조회",
            description = "state를 저장해 두고, DataGSM에서 돌아왔을 때 받은 state와 같은지 비교한다.")
    @SecurityRequirements
    @GetMapping("/datagsm/authorize-url")
    public AuthorizeUrlResponse getAuthorizeUrl() {
        return authService.createAuthorizeUrl();
    }

    @Operation(
            summary = "DataGSM 로그인",
            description = "DataGSM에서 받은 code로 로그인한다. anonymousTestIds를 보내면 주인 없는 결과를 내 결과로 연결한다.")
    @SecurityRequirements
    @PostMapping("/datagsm/callback")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.code(), request.anonymousTestIds());
    }

    @Operation(summary = "토큰 재발급", description = "보낸 refresh 토큰은 더 쓸 수 없고, 새 토큰을 준다.")
    @SecurityRequirements
    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return tokenService.refresh(request.refreshToken());
    }

    @Operation(summary = "로그아웃", description = "본인의 refresh 토큰을 폐기한다.")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(
            @AuthenticationPrincipal Long userId, @Valid @RequestBody RefreshTokenRequest request) {
        tokenService.revoke(userId, request.refreshToken());
    }
}
