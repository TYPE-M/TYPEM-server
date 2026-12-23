package com.typem.server.domain.ai.dto;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.test.service.TestQuestions;
import java.util.List;

/**
 * 추천 이유 요청.
 *
 * @param major 1위 전공
 */
public record AiReasonRequest(AiMajor major, List<AiAnswer> answers) {

    public static AiReasonRequest of(Major major, TestQuestions questions) {
        return new AiReasonRequest(AiMajor.from(major), AiAnswer.listFrom(questions));
    }
}
