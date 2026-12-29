package com.typem.server.domain.test.controller;

import com.typem.server.domain.result.dto.ResultResponse;
import com.typem.server.domain.test.dto.AnswerRequest;
import com.typem.server.domain.test.dto.AnswerResponse;
import com.typem.server.domain.test.dto.StartTestResponse;
import com.typem.server.domain.test.dto.TestState;
import com.typem.server.domain.test.service.TestProgressService;
import com.typem.server.domain.test.service.TestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "검사")
@RestController
@RequiredArgsConstructor
@RequestMapping("/tests")
public class TestController {

    private final TestService testService;
    private final TestProgressService testProgressService;

    @Operation(summary = "검사 시작")
    @SecurityRequirements
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StartTestResponse start() {
        return testService.start();
    }

    @Operation(summary = "검사 이어하기", description = "지금 단계와 진행률, 풀 차례인 문항을 준다.")
    @SecurityRequirements
    @GetMapping("/{testId}")
    public TestState getTest(@PathVariable String testId) {
        return testService.getTest(testId);
    }

    @Operation(
            summary = "답 저장",
            description =
                    "questionId와 answer를 보낸다. 이미 답한 문항이면 답을 바꾼다."
                            + " 성향 검사가 동점(type이 null)일 때만 chosenType을 보낸다."
                            + " majorChoice가 있으면 후보 중 하나를 chosenMajor로 보낸다. 고르지 않고 완료해도 된다.")
    @SecurityRequirements
    @PostMapping("/{testId}/answers")
    public AnswerResponse answer(
            @PathVariable String testId, @Valid @RequestBody AnswerRequest request) {
        return testProgressService.answer(testId, request);
    }

    @Operation(
            summary = "검사 완료",
            description = "결과를 만든다. 다시 호출하면 같은 결과를 준다. 로그인 없이도 되고, 로그인했으면 내 결과로 연결한다.")
    @PostMapping("/{testId}/complete")
    public ResultResponse complete(
            @PathVariable String testId, @AuthenticationPrincipal Long userId) {
        return testProgressService.complete(testId, userId);
    }
}
