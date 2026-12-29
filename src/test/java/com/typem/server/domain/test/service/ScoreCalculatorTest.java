package com.typem.server.domain.test.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.test.service.ScoreCalculator.MajorAnswer;
import com.typem.server.domain.test.service.ScoreCalculator.MajorScore;
import com.typem.server.domain.test.service.ScoreCalculator.TypeAnswer;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ScoreCalculatorTest {

    private final ScoreCalculator calculator = new ScoreCalculator();

    @Test
    @DisplayName("성향은 합계가 높은 쪽으로 정하고, 같으면 비어 있다")
    void decideTrack() {
        assertThat(calculator.decideTrack(typeAnswers(4, 3))).contains(Track.GENERAL);
        assertThat(calculator.decideTrack(typeAnswers(1, 2))).contains(Track.SKILL);
        assertThat(calculator.decideTrack(typeAnswers(5, 5))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"1,1,0", "3,3,50", "5,5,100", "3,4,63", "1,2,13", "4,5,88"})
    @DisplayName("적합도는 평균을 0~100으로 바꿔 반올림한 정수다")
    void fit(int first, int second, int expected) {
        List<MajorAnswer> answers = answers("a", 1, first, second);

        assertThat(calculator.rankScored(answers))
                .extracting(MajorScore::fit)
                .containsExactly(expected);
    }

    @Test
    @DisplayName("한 문항만 답한 전공은 점수가 없다")
    void scoredMajorsOnly() {
        List<MajorAnswer> answers = join(answers("a", 1, 5), answers("b", 2, 4, 4));

        assertThat(calculator.rankScored(answers))
                .extracting(MajorScore::majorId)
                .containsExactly("b");
        assertThat(calculator.rankAnswered(answers))
                .extracting(MajorScore::majorId)
                .containsExactly("a", "b");
    }

    @Test
    @DisplayName("적합도가 같으면 5점이 많은 전공, 그래도 같으면 sort_order 순서다")
    void tieBreak() {
        List<MajorAnswer> answers =
                join(
                        answers("d", 4, 4, 4),
                        answers("c", 3, 3, 5),
                        answers("b", 2, 4, 4),
                        answers("a", 1, 1, 1));

        assertThat(calculator.rankScored(answers))
                .extracting(MajorScore::majorId)
                .containsExactly("c", "b", "d", "a");
    }

    @Test
    @DisplayName("12문항 이상이고 점수가 있는 전공이 3개 이상이고 차이가 20 이상이면 끝난다")
    void finishEarly() {
        List<MajorAnswer> decisive =
                join(
                        answers("a", 1, 5, 5, 5, 5),
                        answers("b", 2, 4, 4, 4, 4),
                        answers("c", 3, 1, 1, 1, 1));

        assertThat(calculator.isFinished(decisive)).isTrue();
        assertThat(calculator.isFinished(decisive.subList(0, 11))).isFalse();
    }

    @Test
    @DisplayName("차이가 20보다 작거나 점수가 있는 전공이 3개보다 적으면 끝나지 않는다")
    void notFinished() {
        List<MajorAnswer> close =
                join(
                        answers("a", 1, 5, 5, 5, 5),
                        answers("b", 2, 5, 5, 4, 4),
                        answers("c", 3, 1, 1, 1, 1));
        List<MajorAnswer> twoMajors =
                join(
                        answers("a", 1, 5, 5, 5, 5, 5, 5),
                        answers("b", 2, 1, 1, 1, 1, 1),
                        answers("c", 3, 1));

        assertThat(calculator.isFinished(close)).isFalse();
        assertThat(calculator.isFinished(twoMajors)).isFalse();
    }

    @Test
    @DisplayName("20문항이면 차이가 없어도 끝난다")
    void finishAtMax() {
        List<MajorAnswer> answers =
                IntStream.range(0, 20)
                        .mapToObj(index -> new MajorAnswer("m" + index % 5, index % 5, 3))
                        .toList();

        assertThat(calculator.isFinished(answers.subList(0, 19))).isFalse();
        assertThat(calculator.isFinished(answers)).isTrue();
    }

    @Test
    @DisplayName("상위 3개 전공 중 점수 차이가 20보다 작고 가장 비슷한 전공을 찾는다")
    void findRival() {
        List<MajorAnswer> answers =
                join(
                        answers("a", 1, 5, 5),
                        answers("b", 2, 5, 4),
                        answers("c", 3, 4, 4),
                        answers("d", 4, 4, 4),
                        answers("e", 5, 1, 1));

        assertThat(calculator.findRival(answers, "a")).contains("b");
        assertThat(calculator.findRival(answers, "b")).contains("a");
        // d는 c와 점수가 같지만 상위 3개가 아니다.
        assertThat(calculator.findRival(answers, "c")).contains("b");
        assertThat(calculator.findRival(answers, "e")).isEmpty();
        assertThat(calculator.findRival(answers, "없는 전공")).isEmpty();
    }

    @Test
    @DisplayName("끝났을 때 상위 3개 중 1위와 20점 미만으로 차이 나는 전공을 1위와 함께 후보로 준다")
    void findChoices() {
        List<MajorAnswer> twoClose =
                join(
                        answers("a", 1, 5, 5, 5, 5, 5),
                        answers("b", 2, 5, 5, 5, 5, 4),
                        answers("c", 3, 3, 3, 3, 3, 3),
                        answers("d", 4, 1, 1, 1, 1, 1));
        List<MajorAnswer> allSame =
                join(
                        answers("a", 1, 3, 3, 3, 3, 3),
                        answers("b", 2, 3, 3, 3, 3, 3),
                        answers("c", 3, 3, 3, 3, 3, 3),
                        answers("d", 4, 3, 3, 3, 3, 3));

        assertThat(calculator.findChoices(twoClose))
                .extracting(MajorScore::majorId)
                .containsExactly("a", "b");
        assertThat(calculator.findChoices(allSame))
                .extracting(MajorScore::majorId)
                .containsExactly("a", "b", "c");
    }

    @Test
    @DisplayName("끝나지 않았거나 1위가 뚜렷하면 후보가 없다")
    void noChoices() {
        List<MajorAnswer> decisive =
                join(
                        answers("a", 1, 5, 5, 5, 5),
                        answers("b", 2, 4, 4, 4, 4),
                        answers("c", 3, 1, 1, 1, 1));
        List<MajorAnswer> notFinished = join(answers("a", 1, 5, 5), answers("b", 2, 5, 5));

        assertThat(calculator.findChoices(decisive)).isEmpty();
        assertThat(calculator.findChoices(notFinished)).isEmpty();
    }

    @Test
    @DisplayName("고른 전공은 1위 점수 + 10으로 1위가 되고 나머지는 10씩 내려간다")
    void rankResult() {
        List<MajorAnswer> answers =
                join(answers("a", 1, 4, 4), answers("b", 2, 3, 4), answers("c", 3, 1, 1));

        assertThat(calculator.rankResult(answers, "b"))
                .extracting(MajorScore::majorId)
                .containsExactly("b", "a", "c");
        assertThat(calculator.rankResult(answers, "b"))
                .extracting(MajorScore::fit)
                .containsExactly(85, 65, 0);
        assertThat(calculator.rankResult(answers, null)).isEqualTo(calculator.rankScored(answers));
    }

    @Test
    @DisplayName("고른 전공의 점수는 100을 넘지 않는다")
    void rankResultMax() {
        List<MajorAnswer> answers = join(answers("a", 1, 5, 5), answers("b", 2, 5, 5));

        assertThat(calculator.rankResult(answers, "b"))
                .extracting(MajorScore::fit)
                .containsExactly(100, 90);
    }

    private static List<TypeAnswer> typeAnswers(int general, int skill) {
        List<TypeAnswer> answers = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            answers.add(new TypeAnswer(Track.GENERAL, general));
            answers.add(new TypeAnswer(Track.SKILL, skill));
        }
        return answers;
    }

    private static List<MajorAnswer> answers(String majorId, int sortOrder, int... answers) {
        return IntStream.of(answers)
                .mapToObj(answer -> new MajorAnswer(majorId, sortOrder, answer))
                .toList();
    }

    @SafeVarargs
    private static List<MajorAnswer> join(List<MajorAnswer>... lists) {
        return List.of(lists).stream().flatMap(List::stream).toList();
    }
}
