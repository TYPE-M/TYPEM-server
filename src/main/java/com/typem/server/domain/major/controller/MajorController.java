package com.typem.server.domain.major.controller;

import com.typem.server.domain.major.dto.MajorDetailResponse;
import com.typem.server.domain.major.dto.MajorListResponse;
import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.major.service.MajorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "전공")
@SecurityRequirements
@RestController
@RequiredArgsConstructor
@RequestMapping("/majors")
public class MajorController {

    private final MajorService majorService;

    @Operation(summary = "전공 목록 조회", description = "track을 보내지 않으면 전체 전공을 준다.")
    @GetMapping
    public MajorListResponse getMajors(@RequestParam(required = false) Track track) {
        return majorService.getMajors(track);
    }

    @Operation(summary = "전공 상세 조회")
    @GetMapping("/{majorId}")
    public MajorDetailResponse getMajor(@PathVariable String majorId) {
        return majorService.getMajor(majorId);
    }
}
