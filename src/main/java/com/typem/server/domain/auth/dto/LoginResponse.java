package com.typem.server.domain.auth.dto;

import com.typem.server.domain.user.entity.User;

public record LoginResponse(String accessToken, String refreshToken, LoginUser user) {

    /** isNew는 이번 로그인으로 처음 만들어진 사용자면 true다. */
    public record LoginUser(Long id, String name, Integer grade, boolean isNew) {}

    public static LoginResponse of(TokenResponse tokens, User user, boolean isNew) {
        return new LoginResponse(
                tokens.accessToken(),
                tokens.refreshToken(),
                new LoginUser(user.getId(), user.getName(), user.getGrade(), isNew));
    }
}
