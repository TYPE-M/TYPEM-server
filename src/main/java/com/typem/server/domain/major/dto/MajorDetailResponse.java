package com.typem.server.domain.major.dto;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import java.util.List;

/** 전공 상세. description과 seniorAdvice는 아직 내용이 없으면 null이다. */
public record MajorDetailResponse(
        String majorId,
        String name,
        Track track,
        String description,
        List<String> coreSkills,
        String seniorAdvice) {

    public static MajorDetailResponse from(Major major) {
        return new MajorDetailResponse(
                major.getId(),
                major.getName(),
                major.getTrack(),
                major.getDescription(),
                List.copyOf(major.getCoreSkills()),
                major.getSeniorAdvice());
    }
}
