package com.typem.server.domain.test.service;

import com.typem.server.domain.major.entity.Track;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/** 검사 점수를 계산하고, 점수로 타입, 전공 순위, 종료 여부를 정한다. */
@Component
public class ScoreCalculator {

    public static final int TYPE_QUESTIONS = 12;
    public static final int MIN_MAJOR_QUESTIONS = 12;
    public static final int MAX_MAJOR_QUESTIONS = 20;
    public static final int MIN_ANSWERS_TO_SCORE = 2;

    /** 더 물어볼 상위 전공 수. */
    public static final int TOP_MAJORS = 3;

    private static final int NEUTRAL_ANSWER = 3;
    private static final int MAX_ANSWER = 5;
    private static final int MIN_SCORED_MAJORS = 3;
    private static final int DECISIVE_GAP = 20;

    /** 사용자가 고른 전공은 1위 점수에 더하고, 나머지 전공은 뺀다. */
    private static final int CHOICE_BONUS = 10;

    private static final int MAX_FIT = 100;

    private static final Comparator<MajorScore> RANKING =
            Comparator.comparingInt(MajorScore::fit)
                    .thenComparingInt(MajorScore::topAnswers)
                    .reversed()
                    .thenComparingInt(MajorScore::sortOrder);

    public record TypeAnswer(Track track, int answer) {}

    public record MajorAnswer(String majorId, int sortOrder, int answer) {}

    /**
     * 전공 하나의 점수.
     *
     * @param fit 적합도 0~100
     * @param answered 답한 문항 수
     * @param topAnswers 5점을 준 문항 수
     */
    public record MajorScore(String majorId, int sortOrder, int fit, int answered, int topAnswers) {

        private MajorScore withFit(int fit) {
            return new MajorScore(majorId, sortOrder, fit, answered, topAnswers);
        }
    }

    /** 합계가 더 높은 타입을 준다. 동점이면 비어 있다. */
    public Optional<Track> decideTrack(List<TypeAnswer> answers) {
        int general = sum(answers, Track.GENERAL);
        int skill = sum(answers, Track.SKILL);
        if (general == skill) {
            return Optional.empty();
        }
        return Optional.of(general > skill ? Track.GENERAL : Track.SKILL);
    }

    /** 한 문항이라도 답한 전공을 순위대로 준다. 다음 문항을 고를 때 쓴다. */
    public List<MajorScore> rankAnswered(List<MajorAnswer> answers) {
        return answers.stream()
                .collect(Collectors.groupingBy(MajorAnswer::majorId))
                .values()
                .stream()
                .map(ScoreCalculator::score)
                .sorted(RANKING)
                .toList();
    }

    /** 점수가 있는 전공(2문항 이상 답한 전공)만 순위대로 준다. 결과에 쓴다. */
    public List<MajorScore> rankScored(List<MajorAnswer> answers) {
        return rankAnswered(answers).stream()
                .filter(score -> score.answered() >= MIN_ANSWERS_TO_SCORE)
                .toList();
    }

    /** 세부 검사를 끝낼 수 있는지 확인한다. */
    public boolean isFinished(List<MajorAnswer> answers) {
        if (answers.size() >= MAX_MAJOR_QUESTIONS) {
            return true;
        }
        if (answers.size() < MIN_MAJOR_QUESTIONS) {
            return false;
        }
        List<MajorScore> scores = rankScored(answers);
        return scores.size() >= MIN_SCORED_MAJORS && !isClose(scores.get(0), scores.get(1));
    }

    /** 세부 검사가 끝났는데 상위 전공의 점수가 1위와 비슷하면 1위와 그 전공들을 순위대로 준다. 고를 필요가 없으면 비어 있다. */
    public List<MajorScore> findChoices(List<MajorAnswer> answers) {
        if (!isFinished(answers)) {
            return List.of();
        }
        List<MajorScore> top = rankScored(answers).stream().limit(TOP_MAJORS).toList();
        List<MajorScore> close =
                top.stream().filter(score -> isClose(top.getFirst(), score)).toList();
        return close.size() > 1 ? close : List.of();
    }

    /**
     * 결과에 쓸 최종 순위를 준다. 고른 전공을 1위로 올리고 나머지 전공과 점수 차이를 벌린다.
     *
     * @param chosenMajorId 사용자가 고른 전공. 고르지 않았으면 null이고 점수 순위를 그대로 준다.
     */
    public List<MajorScore> rankResult(List<MajorAnswer> answers, String chosenMajorId) {
        List<MajorScore> ranking = rankScored(answers);
        if (chosenMajorId == null) {
            return ranking;
        }
        int chosenFit = Math.min(MAX_FIT, ranking.getFirst().fit() + CHOICE_BONUS);
        return Stream.concat(
                        ranking.stream()
                                .filter(score -> score.majorId().equals(chosenMajorId))
                                .map(score -> score.withFit(chosenFit)),
                        ranking.stream()
                                .filter(score -> !score.majorId().equals(chosenMajorId))
                                .map(score ->
                                        score.withFit(Math.max(0, score.fit() - CHOICE_BONUS))))
                .toList();
    }

    /** 두 전공의 점수가 비슷해 더 물어봐야 하는지 확인한다. */
    public boolean isClose(MajorScore first, MajorScore second) {
        return Math.abs(first.fit() - second.fit()) < DECISIVE_GAP;
    }

    /** 상위 전공 중 이 전공과 점수가 가장 비슷한 전공을 준다. 비슷한 전공이 없으면 비어 있다. */
    public Optional<String> findRival(List<MajorAnswer> answers, String majorId) {
        List<MajorScore> ranking = rankAnswered(answers);
        return ranking.stream()
                .filter(score -> score.majorId().equals(majorId))
                .findFirst()
                .flatMap(target ->
                        ranking.stream()
                                .limit(TOP_MAJORS)
                                .filter(score -> !score.majorId().equals(majorId))
                                .filter(score -> isClose(target, score))
                                .min(
                                        Comparator.comparingInt(
                                                score -> Math.abs(target.fit() - score.fit()))))
                .map(MajorScore::majorId);
    }

    private static int sum(List<TypeAnswer> answers, Track track) {
        return answers.stream()
                .filter(answer -> answer.track() == track)
                .mapToInt(answer -> answer.answer() - NEUTRAL_ANSWER)
                .sum();
    }

    private static MajorScore score(Collection<MajorAnswer> answers) {
        MajorAnswer first = answers.iterator().next();
        double average =
                answers.stream()
                        .mapToInt(answer -> answer.answer() - NEUTRAL_ANSWER)
                        .average()
                        .orElseThrow();
        int topAnswers =
                (int) answers.stream().filter(answer -> answer.answer() == MAX_ANSWER).count();
        return new MajorScore(
                first.majorId(),
                first.sortOrder(),
                (int) Math.round((average + 2) / 4 * 100),
                answers.size(),
                topAnswers);
    }
}
