package com.typem.server.domain.admin.controller;

import com.typem.server.domain.admin.dto.AdminMajorListResponse;
import com.typem.server.domain.admin.dto.AdminMajorResponse;
import com.typem.server.domain.admin.dto.UpdateMajorRequest;
import com.typem.server.domain.admin.dto.UpdateRoadmapRequest;
import com.typem.server.domain.admin.service.AdminMajorService;
import com.typem.server.domain.admin.service.AdminRoadmapService;
import com.typem.server.domain.roadmap.dto.RoadmapResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "관리자 전공")
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/majors")
public class AdminMajorController {

    private final AdminMajorService adminMajorService;
    private final AdminRoadmapService adminRoadmapService;

    @Operation(summary = "전공 목록 조회", description = "고칠 수 있는 글을 모두 담아 준다.")
    @GetMapping
    public AdminMajorListResponse getMajors() {
        return adminMajorService.getMajors();
    }

    @Operation(
            summary = "전공 글 수정",
            description =
                    "글 전체를 바꾼다. seniorAdvice를 빼면 선배 조언을 비운다."
                            + " version이 지금 버전과 다르면 409를 주고, 빼면 비교하지 않는다.")
    @PutMapping("/{majorId}")
    public AdminMajorResponse update(
            @PathVariable String majorId, @Valid @RequestBody UpdateMajorRequest request) {
        return adminMajorService.update(majorId, request);
    }

    @Operation(
            summary = "로드맵 수정",
            description =
                    "단계와 항목 전체를 보낸 순서대로 바꾼다. 기존 항목은 itemId를 보내야 체크 기록이 남고,"
                            + " 새 항목은 itemId 없이 보낸다. 빠진 항목은 체크 기록과 함께 지운다."
                            + " version이 지금 버전과 다르면 409를 주고, 빼면 비교하지 않는다.")
    @PutMapping("/{majorId}/roadmap")
    public RoadmapResponse updateRoadmap(
            @PathVariable String majorId, @Valid @RequestBody UpdateRoadmapRequest request) {
        return adminRoadmapService.update(majorId, request);
    }
}
