package com.typem.server.domain.test.service;

import com.typem.server.domain.test.entity.AptitudeTest;
import com.typem.server.domain.test.entity.Question;
import com.typem.server.domain.test.entity.TestQuestion;
import com.typem.server.domain.test.repository.QuestionRepository;
import com.typem.server.domain.test.service.ScoreCalculator.MajorScore;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 기본 문항에서 고른다. 전공마다 1문항씩 낸 뒤, 순위가 높은 전공을 더 물어보고, 1위와 점수가 비슷한 전공에 집중한다. */
@Component
@RequiredArgsConstructor
public class BankMajorQuestionSelector implements MajorQuestionSelector {

    private static final int TOP_MAJORS = 3;

    private final QuestionRepository questionRepository;
    private final ScoreCalculator scoreCalculator;

    @Override
    public TestQuestion selectNext(AptitudeTest test, TestQuestions asked) {
        List<MajorScore> ranking = scoreCalculator.rankAnswered(asked.majorAnswers());
        // 전공별로 아직 내지 않은 첫 문항. 전공 순서를 유지한다.
        Map<String, Question> candidates =
                questionRepository.findMajorQuestions(test.getTrack()).stream()
                        .filter(question -> !asked.containsBank(question.getId()))
                        .collect(
                                Collectors.toMap(
                                        question -> question.getMajor().getId(),
                                        question -> question,
                                        (first, second) -> first,
                                        LinkedHashMap::new));

        Question next =
                Stream.concat(unanswered(candidates, ranking), byPriority(candidates, ranking))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("낼 수 있는 기본 문항이 없습니다."));
        return TestQuestion.fromBank(test, asked.nextNumber(), next);
    }

    /** 아직 한 문항도 답하지 않은 전공의 문항. */
    private static Stream<Question> unanswered(
            Map<String, Question> candidates, List<MajorScore> ranking) {
        Set<String> answered =
                ranking.stream().map(MajorScore::majorId).collect(Collectors.toSet());
        return candidates.entrySet().stream()
                .filter(entry -> !answered.contains(entry.getKey()))
                .map(Map.Entry::getValue);
    }

    /** 집중할 전공은 답한 문항이 적은 순서로, 나머지는 순위대로 본다. */
    private Stream<Question> byPriority(
            Map<String, Question> candidates, List<MajorScore> ranking) {
        List<MajorScore> focused = focused(ranking);
        return Stream.concat(
                        focused.stream().sorted(Comparator.comparingInt(MajorScore::answered)),
                        ranking.stream().filter(score -> !focused.contains(score)))
                .map(score -> candidates.get(score.majorId()))
                .filter(Objects::nonNull);
    }

    /** 상위 3개 전공. 모두 점수가 있고 1위와 비슷한 전공이 있으면 그 전공과 1위만 준다. */
    private List<MajorScore> focused(List<MajorScore> ranking) {
        List<MajorScore> top = ranking.stream().limit(TOP_MAJORS).toList();
        if (top.stream()
                .anyMatch(score -> score.answered() < ScoreCalculator.MIN_ANSWERS_TO_SCORE)) {
            return top;
        }
        List<MajorScore> close =
                top.stream()
                        .filter(score -> scoreCalculator.isClose(top.getFirst(), score))
                        .toList();
        return close.size() > 1 ? close : top;
    }
}
