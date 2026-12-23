package com.typem.server.domain.result.controller;

import com.typem.server.domain.result.dto.MyResultsResponse;
import com.typem.server.domain.result.service.ResultService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "내 결과")
@RestController
@RequiredArgsConstructor
@RequestMapping("/users/me/results")
public class MyResultController {

    private final ResultService resultService;

    @Operation(summary = "내 결과 목록 조회", description = "최신순으로 준다.")
    @GetMapping
    public MyResultsResponse getMyResults(@AuthenticationPrincipal Long userId) {
        return resultService.getMyResults(userId);
    }

    @Operation(summary = "내 결과 삭제", description = "결과와 함께 그 검사와 답변도 지운다. 공유 링크도 열리지 않는다.")
    @DeleteMapping("/{resultId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMyResult(
            @AuthenticationPrincipal Long userId, @PathVariable String resultId) {
        resultService.deleteMyResult(userId, resultId);
    }
}
