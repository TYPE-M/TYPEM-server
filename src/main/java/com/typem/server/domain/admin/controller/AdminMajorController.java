package com.typem.server.domain.admin.controller;

import com.typem.server.domain.admin.dto.AdminMajorListResponse;
import com.typem.server.domain.admin.dto.AdminMajorResponse;
import com.typem.server.domain.admin.dto.UpdateMajorRequest;
import com.typem.server.domain.admin.service.AdminMajorService;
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

    @Operation(summary = "전공 목록 조회", description = "고칠 수 있는 글을 모두 담아 준다.")
    @GetMapping
    public AdminMajorListResponse getMajors() {
        return adminMajorService.getMajors();
    }

    @Operation(summary = "전공 글 수정", description = "글 전체를 바꾼다. seniorAdvice를 빼면 선배 조언을 비운다.")
    @PutMapping("/{majorId}")
    public AdminMajorResponse update(
            @PathVariable String majorId, @Valid @RequestBody UpdateMajorRequest request) {
        return adminMajorService.update(majorId, request);
    }
}
