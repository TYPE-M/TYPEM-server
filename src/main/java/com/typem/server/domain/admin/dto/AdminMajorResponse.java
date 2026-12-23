package com.typem.server.domain.admin.dto;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import java.time.LocalDateTime;
import java.util.List;

public record AdminMajorResponse(
        String majorId,
        String name,
        Track track,
        String description,
        String detail,
        List<String> coreSkills,
        String seniorAdvice,
        LocalDateTime updatedAt) {

    public static AdminMajorResponse from(Major major) {
        return new AdminMajorResponse(
                major.getId(),
                major.getName(),
                major.getTrack(),
                major.getDescription(),
                major.getDetail(),
                List.copyOf(major.getCoreSkills()),
                major.getSeniorAdvice(),
                major.getUpdatedAt());
    }
}
