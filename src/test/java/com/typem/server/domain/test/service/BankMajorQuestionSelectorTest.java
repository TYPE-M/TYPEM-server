package com.typem.server.domain.test.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.test.entity.AptitudeTest;
import com.typem.server.domain.test.entity.Question;
import com.typem.server.domain.test.entity.TestQuestion;
import com.typem.server.domain.test.repository.QuestionRepository;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BankMajorQuestionSelectorTest {

    private final AptitudeTest test = AptitudeTest.create();
    private final Major frontend = major("frontend", 1);
    private final Major uiux = major("uiux", 2);
    private final Major game = major("game", 3);
    private final List<TestQuestion> asked = new ArrayList<>();

    @Test
    @DisplayName("상위 3개 전공에 점수가 생기면 1위와 비슷한 전공에만 집중한다")
    void focusOnCloseMajors() {
        answer(frontend, 5, 5, 5);
        answer(uiux, 5, 5, 4);
        answer(game, 3, 3);

        assertThat(nextMajor()).isEqualTo("frontend");
        answer(frontend, 5);
        assertThat(nextMajor()).isEqualTo("uiux");
    }

    @Test
    @DisplayName("상위 3개 전공에 아직 점수가 없으면 적게 답한 전공부터 묻는다")
    void scoreTopMajorsFirst() {
        answer(frontend, 5, 5);
        answer(uiux, 5, 5);
        answer(game, 3);

        assertThat(nextMajor()).isEqualTo("game");
    }

    @Test
    @DisplayName("1위와 비슷한 전공이 없으면 상위 3개 전공을 고르게 묻는다")
    void noCloseMajor() {
        answer(frontend, 5, 5, 5);
        answer(uiux, 3, 3, 3);
        answer(game, 1, 1);

        assertThat(nextMajor()).isEqualTo("game");
    }

    private String nextMajor() {
        List<Question> bank = List.of(bank(frontend), bank(uiux), bank(game));
        QuestionRepository repository = mock(QuestionRepository.class);
        given(repository.findMajorQuestions(any())).willReturn(bank);
        return new BankMajorQuestionSelector(repository, new ScoreCalculator())
                .selectNext(test, new TestQuestions(asked))
                .getMajor()
                .getId();
    }

    private void answer(Major major, int... answers) {
        for (int answer : answers) {
            TestQuestion question = TestQuestion.fromAi(test, asked.size() + 1, major, "문항");
            question.answer(answer);
            asked.add(question);
        }
    }

    private static Question bank(Major major) {
        String id = major.getId() + "-1";
        Question question = mock(Question.class);
        given(question.getId()).willReturn(id);
        given(question.getMajor()).willReturn(major);
        return question;
    }

    private static Major major(String id, int sortOrder) {
        Major major = mock(Major.class);
        given(major.getId()).willReturn(id);
        given(major.getSortOrder()).willReturn(sortOrder);
        given(major.getTrack()).willReturn(Track.GENERAL);
        return major;
    }
}
