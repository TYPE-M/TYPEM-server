package com.typem.server.domain.roadmap.controller;

import com.typem.server.domain.roadmap.dto.RoadmapResponse;
import com.typem.server.domain.roadmap.service.RoadmapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "로드맵")
@SecurityRequirements
@RestController
@RequiredArgsConstructor
public class RoadmapController {

    private final RoadmapService roadmapService;

    @Operation(
            summary = "전공 로드맵 조회",
            description = "단계와 항목을 순서대로 준다. 추천 자료가 없는 항목은 resource가 null이다.")
    @GetMapping("/majors/{majorId}/roadmap")
    public RoadmapResponse getRoadmap(@PathVariable String majorId) {
        return roadmapService.getRoadmap(majorId);
    }
}
