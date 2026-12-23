package com.typem.server.domain.user.dto;

import com.typem.server.domain.user.entity.Role;
import com.typem.server.domain.user.entity.User;

/** 내 정보. DataGSM에 정보가 없는 계정은 name이, 학생이 아니면 grade가 null이다. */
public record MyInfoResponse(Long id, String name, Integer grade, Role role) {

    public static MyInfoResponse from(User user) {
        return new MyInfoResponse(user.getId(), user.getName(), user.getGrade(), user.getRole());
    }
}
