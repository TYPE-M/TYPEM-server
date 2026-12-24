package com.typem.server.domain.ai.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.test.entity.TestQuestion;
import com.typem.server.domain.test.service.TestQuestions;
import java.util.List;

/**
 * 맞춤 문항 요청.
 *
 * @param major 물어볼 전공
 * @param askedTexts 이미 낸 문항
 * @param rivalMajor 점수가 비슷해 구분해야 하는 전공. 없으면 null이고 보내지 않는다.
 */
public record AiQuestionRequest(
        AiMajor major,
        List<AiAnswer> answers,
        List<String> askedTexts,
        @JsonInclude(JsonInclude.Include.NON_NULL) AiMajor rivalMajor) {

    public static AiQuestionRequest of(Major major, TestQuestions questions, Major rival) {
        return new AiQuestionRequest(
                AiMajor.from(major),
                AiAnswer.listFrom(questions),
                questions.all().stream().map(TestQuestion::getText).toList(),
                rival == null ? null : AiMajor.from(rival));
    }
}
