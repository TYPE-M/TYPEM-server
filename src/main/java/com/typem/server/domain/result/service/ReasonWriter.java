package com.typem.server.domain.result.service;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.test.entity.TestQuestion;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** 1위 전공에서 점수가 높았던 문항으로 추천 이유를 쓴다. */
@Component
public class ReasonWriter {

    private static final int HIGH_ANSWER = 4;
    private static final int MAX_QUOTES = 2;

    /**
     * @param answered 답한 세부 문항 전체
     * @param chosen 점수가 비슷해 사용자가 직접 고른 전공이면 true
     */
    public String write(Major top, List<TestQuestion> answered, boolean chosen) {
        String quotes =
                answered.stream()
                        .filter(question -> question.getMajor().getId().equals(top.getId()))
                        .filter(question -> question.getAnswer() >= HIGH_ANSWER)
                        .sorted(Comparator.comparing(TestQuestion::getAnswer).reversed())
                        .limit(MAX_QUOTES)
                        .map(question -> "‘" + question.getText() + "’")
                        .collect(Collectors.joining(", "));
        if (quotes.isEmpty() && chosen) {
            return "점수가 비슷한 전공 중에서 직접 고른 전공은 %s입니다.".formatted(top.getName());
        }
        if (quotes.isEmpty()) {
            return "뚜렷하게 끌린 분야는 없었지만 답변 중 점수가 가장 높았던 전공은 %s입니다.".formatted(top.getName());
        }
        return "%s에 높은 점수를 줬어요. 그래서 1순위로 추천하는 전공은 %s입니다.".formatted(quotes, top.getName());
    }
}
