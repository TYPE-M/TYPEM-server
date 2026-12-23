package com.typem.server.domain.major.dto;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import java.util.List;

public record MajorListResponse(List<MajorSummary> majors) {

    public record MajorSummary(String majorId, String name, Track track, String description) {}

    public static MajorListResponse from(List<Major> majors) {
        return new MajorListResponse(
                majors.stream()
                        .map(major ->
                                new MajorSummary(
                                        major.getId(),
                                        major.getName(),
                                        major.getTrack(),
                                        major.getDescription()))
                        .toList());
    }
}
