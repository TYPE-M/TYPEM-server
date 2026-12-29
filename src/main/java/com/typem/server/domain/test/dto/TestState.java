package com.typem.server.domain.test.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.test.entity.QuestionSource;
import com.typem.server.domain.test.entity.TestPhase;
import com.typem.server.domain.test.entity.TestQuestion;
import java.util.List;

/**
 * 검사의 현재 상태. 검사 API 응답이 함께 쓴다.
 *
 * @param majorChoice 점수가 비슷해 직접 고를 전공. 고를 필요가 없거나 이미 결과가 나왔으면 null이다
 */
public record TestState(
        String testId,
        TestPhase phase,
        Progress progress,
        QuestionItem question,
        TypeResult typeResult,
        boolean finished,
        MajorChoice majorChoice) {

    /** TYPE 단계는 total, MAJOR 단계는 min과 max를 준다. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Progress(int answered, Integer total, Integer min, Integer max) {

        public static Progress ofType(int answered, int total) {
            return new Progress(answered, total, null, null);
        }

        public static Progress ofMajor(int answered, int min, int max) {
            return new Progress(answered, null, min, max);
        }
    }

    public record QuestionItem(Long id, String text, QuestionSource source) {

        public static QuestionItem from(TestQuestion question) {
            return new QuestionItem(question.getId(), question.getText(), question.getSource());
        }
    }

    /** 동점이고 아직 고르지 않았으면 type이 null이다. */
    public record TypeResult(Track type, boolean tie) {}

    /**
     * @param candidates 고를 수 있는 전공. 점수가 높은 순서다
     * @param chosen 고른 전공의 id. 아직 고르지 않았으면 null이다
     */
    public record MajorChoice(List<Candidate> candidates, String chosen) {

        public record Candidate(String majorId, String name) {

            public static Candidate from(Major major) {
                return new Candidate(major.getId(), major.getName());
            }
        }
    }
}
