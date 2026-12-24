package com.typem.server.domain.admin.controller;

import com.typem.server.domain.admin.dto.AdminQuestionListResponse;
import com.typem.server.domain.admin.dto.AdminQuestionResponse;
import com.typem.server.domain.admin.dto.CreateQuestionRequest;
import com.typem.server.domain.admin.dto.UpdateQuestionRequest;
import com.typem.server.domain.admin.service.AdminQuestionService;
import com.typem.server.domain.major.entity.Track;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "관리자 문항")
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/questions")
public class AdminQuestionController {

    private final AdminQuestionService adminQuestionService;

    @Operation(summary = "문항 목록 조회", description = "보낸 조건으로만 거른다. 성향 문항은 majorId가 null이다.")
    @GetMapping
    public AdminQuestionListResponse getQuestions(
            @RequestParam(required = false) Track track,
            @RequestParam(required = false) String majorId,
            @RequestParam(required = false) Boolean active) {
        return adminQuestionService.getQuestions(track, majorId, active);
    }

    @Operation(summary = "세부 문항 추가", description = "전공의 맨 뒤에 활성 문항으로 추가한다.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminQuestionResponse create(@Valid @RequestBody CreateQuestionRequest request) {
        return adminQuestionService.create(request);
    }

    @Operation(
            summary = "문항 수정",
            description =
                    "보낸 값만 바꾼다. 성향 문항은 비활성화할 수 없다." + " 활성 세부 문항이 타입에 20개, 전공에 2개보다 적어지면 409를 준다.")
    @PatchMapping("/{questionId}")
    public AdminQuestionResponse update(
            @PathVariable String questionId, @Valid @RequestBody UpdateQuestionRequest request) {
        return adminQuestionService.update(questionId, request);
    }

    @Operation(
            summary = "문항 삭제",
            description =
                    "성향 문항은 삭제할 수 없다. 활성 세부 문항이 타입에 20개, 전공에 2개보다 적어지면 409를 준다."
                            + " 이미 낸 검사와 결과는 그대로 둔다.")
    @DeleteMapping("/{questionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String questionId) {
        adminQuestionService.delete(questionId);
    }
}
