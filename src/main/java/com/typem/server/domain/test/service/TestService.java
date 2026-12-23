package com.typem.server.domain.test.service;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.result.repository.ResultRepository;
import com.typem.server.domain.test.dto.AnswerRequest;
import com.typem.server.domain.test.dto.AnswerResponse;
import com.typem.server.domain.test.dto.StartTestResponse;
import com.typem.server.domain.test.dto.TestState;
import com.typem.server.domain.test.dto.TestState.Progress;
import com.typem.server.domain.test.dto.TestState.QuestionItem;
import com.typem.server.domain.test.dto.TestState.TypeResult;
import com.typem.server.domain.test.entity.AptitudeTest;
import com.typem.server.domain.test.entity.TestPhase;
import com.typem.server.domain.test.entity.TestQuestion;
import com.typem.server.domain.test.repository.AptitudeTestRepository;
import com.typem.server.domain.test.repository.QuestionRepository;
import com.typem.server.domain.test.repository.TestQuestionRepository;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TestService {

    private final AptitudeTestRepository testRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final QuestionRepository questionRepository;
    private final ResultRepository resultRepository;
    private final MajorQuestionSelector majorQuestionSelector;
    private final ScoreCalculator scoreCalculator;

    public StartTestResponse start() {
        AptitudeTest test = testRepository.save(AptitudeTest.create());
        askTypeQuestion(test, new TestQuestions(List.of()));
        return StartTestResponse.from(currentState(test));
    }

    @Transactional(readOnly = true)
    public TestState getTest(String testId) {
        return testRepository
                .findById(testId)
                .map(this::currentState)
                .orElseThrow(() -> new BusinessException(ErrorCode.TEST_NOT_FOUND));
    }

    public AnswerResponse answer(String testId, AnswerRequest request) {
        AptitudeTest test =
                testRepository
                        .findByIdForUpdate(testId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.TEST_NOT_FOUND));
        if (isAnswer(request)) {
            answerQuestion(test, request.questionId(), request.answer());
        } else if (isTypeChoice(request)) {
            chooseType(test, request.chosenType());
        } else {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return AnswerResponse.from(currentState(test));
    }

    private static boolean isAnswer(AnswerRequest request) {
        return request.questionId() != null
                && request.answer() != null
                && request.chosenType() == null;
    }

    private static boolean isTypeChoice(AnswerRequest request) {
        return request.questionId() == null
                && request.answer() == null
                && request.chosenType() != null;
    }

    private void answerQuestion(AptitudeTest test, Long questionId, Integer answer) {
        TestQuestions questions = findQuestions(test);
        TestQuestion question =
                questions
                        .find(questionId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_NOT_IN_TEST));
        if (answer.equals(question.getAnswer())) {
            // 같은 답을 다시 보낸 요청이다. 바꿀 것이 없으니 현재 상태만 준다.
            return;
        }
        if (question.isTypeQuestion() && test.getPhase() == TestPhase.MAJOR) {
            throw new BusinessException(ErrorCode.TYPE_ANSWER_LOCKED);
        }
        if (resultRepository.existsByTestId(test.getId())) {
            throw new BusinessException(ErrorCode.TEST_ALREADY_COMPLETED);
        }
        question.answer(answer);
        askNext(test, questions);
    }

    private void chooseType(AptitudeTest test, Track chosenType) {
        if (test.isTypeTie() && test.getTrack() == chosenType) {
            // 같은 선택을 다시 보낸 요청이다.
            return;
        }
        TestQuestions questions = findQuestions(test);
        if (!isWaitingForChoice(test, questions)) {
            throw new BusinessException(ErrorCode.TYPE_CHOICE_NOT_ALLOWED);
        }
        test.chooseTrack(chosenType);
        askMajorQuestion(test, questions);
    }

    /** 답하지 않은 문항이 없으면 다음 문항을 낸다. 동점이거나 검사가 끝났으면 내지 않는다. */
    private void askNext(AptitudeTest test, TestQuestions questions) {
        if (questions.pending().isPresent()) {
            return;
        }
        if (test.getPhase() == TestPhase.TYPE) {
            if (questions.typeAnswers().size() < ScoreCalculator.TYPE_QUESTIONS) {
                askTypeQuestion(test, questions);
                return;
            }
            scoreCalculator.decideTrack(questions.typeAnswers()).ifPresent(test::decideTrack);
        }
        if (test.getPhase() == TestPhase.MAJOR
                && !scoreCalculator.isFinished(questions.majorAnswers())) {
            askMajorQuestion(test, questions);
        }
    }

    private void askTypeQuestion(AptitudeTest test, TestQuestions asked) {
        TestQuestion next =
                questionRepository.findTypeQuestions().stream()
                        .filter(question -> !asked.containsBank(question.getId()))
                        .findFirst()
                        .map(question -> TestQuestion.fromBank(test, asked.nextNumber(), question))
                        .orElseThrow(() -> new IllegalStateException("낼 수 있는 성향 문항이 없습니다."));
        testQuestionRepository.save(next);
    }

    private void askMajorQuestion(AptitudeTest test, TestQuestions asked) {
        testQuestionRepository.save(majorQuestionSelector.selectNext(test, asked));
    }

    private TestState currentState(AptitudeTest test) {
        TestQuestions questions = findQuestions(test);
        boolean finished = scoreCalculator.isFinished(questions.majorAnswers());
        QuestionItem question =
                finished ? null : questions.pending().map(QuestionItem::from).orElse(null);
        return new TestState(
                test.getId(),
                test.getPhase(),
                progress(test, questions),
                question,
                typeResult(test, questions),
                finished);
    }

    private static Progress progress(AptitudeTest test, TestQuestions questions) {
        if (test.getPhase() == TestPhase.TYPE) {
            return Progress.ofType(questions.typeAnswers().size(), ScoreCalculator.TYPE_QUESTIONS);
        }
        return Progress.ofMajor(
                questions.majorAnswers().size(),
                ScoreCalculator.MIN_MAJOR_QUESTIONS,
                ScoreCalculator.MAX_MAJOR_QUESTIONS);
    }

    private static TypeResult typeResult(AptitudeTest test, TestQuestions questions) {
        if (isWaitingForChoice(test, questions)) {
            return new TypeResult(null, true);
        }
        return test.getPhase() == TestPhase.MAJOR
                ? new TypeResult(test.getTrack(), test.isTypeTie())
                : null;
    }

    /** 성향 문항에 모두 답했는데도 TYPE 단계면 동점이다. */
    private static boolean isWaitingForChoice(AptitudeTest test, TestQuestions questions) {
        return test.getPhase() == TestPhase.TYPE
                && questions.typeAnswers().size() == ScoreCalculator.TYPE_QUESTIONS;
    }

    private TestQuestions findQuestions(AptitudeTest test) {
        return new TestQuestions(testQuestionRepository.findAllInTest(test.getId()));
    }
}
