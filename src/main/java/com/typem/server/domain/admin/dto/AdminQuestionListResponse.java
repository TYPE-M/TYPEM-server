package com.typem.server.domain.admin.dto;

import com.typem.server.domain.test.entity.Question;
import java.util.List;

public record AdminQuestionListResponse(List<AdminQuestionResponse> questions) {

    public static AdminQuestionListResponse from(List<Question> questions) {
        return new AdminQuestionListResponse(
                questions.stream().map(AdminQuestionResponse::from).toList());
    }
}
