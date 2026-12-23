package com.typem.server.domain.result.controller;

import com.typem.server.domain.result.dto.ResultResponse;
import com.typem.server.domain.result.service.ResultService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "결과")
@SecurityRequirements
@RestController
@RequiredArgsConstructor
@RequestMapping("/results")
public class ResultController {

    private final ResultService resultService;

    @Operation(summary = "결과 조회", description = "공유 링크로 누구나 볼 수 있다.")
    @GetMapping("/{resultId}")
    public ResultResponse getResult(@PathVariable String resultId) {
        return resultService.getResult(resultId);
    }
}
