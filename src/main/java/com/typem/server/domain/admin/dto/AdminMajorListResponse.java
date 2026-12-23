package com.typem.server.domain.admin.dto;

import com.typem.server.domain.major.entity.Major;
import java.util.List;

public record AdminMajorListResponse(List<AdminMajorResponse> majors) {

    public static AdminMajorListResponse from(List<Major> majors) {
        return new AdminMajorListResponse(majors.stream().map(AdminMajorResponse::from).toList());
    }
}
