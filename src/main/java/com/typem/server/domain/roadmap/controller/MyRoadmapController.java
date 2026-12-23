package com.typem.server.domain.roadmap.controller;

import com.typem.server.domain.roadmap.dto.MyRoadmapsResponse;
import com.typem.server.domain.roadmap.dto.RoadmapCheckRequest;
import com.typem.server.domain.roadmap.dto.RoadmapCheckResponse;
import com.typem.server.domain.roadmap.dto.RoadmapProgressResponse;
import com.typem.server.domain.roadmap.service.RoadmapCheckService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "내 로드맵")
@RestController
@RequiredArgsConstructor
@RequestMapping("/users/me/roadmaps")
public class MyRoadmapController {

    private final RoadmapCheckService roadmapCheckService;

    @Operation(summary = "내 로드맵 목록 조회", description = "하나라도 체크한 전공을 최근에 체크한 순서로 준다.")
    @GetMapping
    public MyRoadmapsResponse getMyRoadmaps(@AuthenticationPrincipal Long userId) {
        return roadmapCheckService.getMyRoadmaps(userId);
    }

    @Operation(summary = "전공 로드맵 진행 상황 조회", description = "체크한 항목을 로드맵 순서대로 준다.")
    @GetMapping("/{majorId}/progress")
    public RoadmapProgressResponse getProgress(
            @AuthenticationPrincipal Long userId, @PathVariable String majorId) {
        return roadmapCheckService.getProgress(userId, majorId);
    }

    @Operation(
            summary = "로드맵 항목 체크",
            description = "done이 true면 체크하고 false면 해제한다. 여러 번 보내도 결과가 같다.")
    @PutMapping("/{majorId}/items/{itemId}")
    public RoadmapCheckResponse check(
            @AuthenticationPrincipal Long userId,
            @PathVariable String majorId,
            @PathVariable String itemId,
            @Valid @RequestBody RoadmapCheckRequest request) {
        return roadmapCheckService.check(userId, majorId, itemId, request.done());
    }
}
