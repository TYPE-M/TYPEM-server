package com.typem.server.domain.ai.dto;

import com.typem.server.domain.test.entity.TestQuestion;
import com.typem.server.domain.test.service.TestQuestions;
import java.util.List;

/**
 * AI 서버에 보내는 답변. 이름이나 학번 같은 개인정보는 넣지 않는다.
 *
 * @param majorName 성향 문항이면 null
 */
public record AiAnswer(String majorName, String text, int answer) {

    static List<AiAnswer> listFrom(TestQuestions questions) {
        return questions.all().stream()
                .filter(TestQuestion::isAnswered)
                .map(AiAnswer::from)
                .toList();
    }

    private static AiAnswer from(TestQuestion question) {
        return new AiAnswer(
                question.isTypeQuestion() ? null : question.getMajor().getName(),
                question.getText(),
                question.getAnswer());
    }
}
