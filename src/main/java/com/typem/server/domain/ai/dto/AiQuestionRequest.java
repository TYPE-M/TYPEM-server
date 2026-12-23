package com.typem.server.domain.ai.dto;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.test.entity.TestQuestion;
import com.typem.server.domain.test.service.TestQuestions;
import java.util.List;

/**
 * 맞춤 문항 요청.
 *
 * @param major 물어볼 전공
 * @param askedTexts 이미 낸 문항
 */
public record AiQuestionRequest(AiMajor major, List<AiAnswer> answers, List<String> askedTexts) {

    public static AiQuestionRequest of(Major major, TestQuestions questions) {
        return new AiQuestionRequest(
                AiMajor.from(major),
                AiAnswer.listFrom(questions),
                questions.all().stream().map(TestQuestion::getText).toList());
    }
}
