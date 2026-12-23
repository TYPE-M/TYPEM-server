package com.typem.server.domain.ai.dto;

import com.typem.server.domain.major.entity.Major;

/** AI 서버에 보내는 전공. */
public record AiMajor(String id, String name, String description) {

    public static AiMajor from(Major major) {
        return new AiMajor(major.getId(), major.getName(), major.getDescription());
    }
}
