package com.typem.server.domain.test.service;

import com.typem.server.domain.ai.dto.AiDraft;
import com.typem.server.domain.ai.dto.AiQuestionRequest;
import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.result.repository.ResultRepository;
import com.typem.server.domain.test.dto.AnswerRequest;
import com.typem.server.domain.test.dto.AnswerResponse;
import com.typem.server.domain.test.dto.StartTestResponse;
import com.typem.server.domain.test.dto.TestState;
import com.typem.server.domain.test.dto.TestState.MajorChoice;
import com.typem.server.domain.test.dto.TestState.MajorChoice.Candidate;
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
import java.util.Optional;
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

    /**
     * 이 답을 저장하면 AI 문항을 낼 차례인지 미리 보고, AI 서버에 보낼 요청을 준다. 저장하지는 않는다.
     *
     * <p>잘못된 요청이면 비어 있다. 에러는 {@link #answer}가 준다.
     */
    @Transactional(readOnly = true)
    public Optional<AiQuestionRequest> findNextAiQuestion(String testId, AnswerRequest request) {
        // 타입이 정해진 직후에는 전공마다 기본 문항을 먼저 내므로 세부 검사 중일 때만 본다.
        AptitudeTest test = testRepository.findById(testId).orElse(null);
        if (test == null || test.getPhase() != TestPhase.MAJOR || !isAnswer(request)) {
            return Optional.empty();
        }
        TestQuestions questions = findQuestions(test);
        boolean changed =
                questions
                        .find(request.questionId())
                        .filter(question -> !question.isTypeQuestion())
                        .filter(question -> !request.answer().equals(question.getAnswer()))
                        .isPresent();
        if (!changed || resultRepository.existsByTestId(testId)) {
            return Optional.empty();
        }
        TestQuestions next = questions.withAnswer(request.questionId(), request.answer());
        if (next.pending().isPresent() || scoreCalculator.isFinished(next.majorAnswers())) {
            return Optional.empty();
        }
        return aiRequest(majorQuestionSelector.selectNext(test, next).getMajor(), next);
    }

    public AnswerResponse answer(String testId, AnswerRequest request) {
        return answer(testId, request, null);
    }

    /**
     * @param draft AI가 미리 만든 다음 문항. 없으면 null이고 기본 문항을 낸다.
     */
    public AnswerResponse answer(
            String testId, AnswerRequest request, AiDraft<AiQuestionRequest> draft) {
        AptitudeTest test =
                testRepository
                        .findByIdForUpdate(testId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.TEST_NOT_FOUND));
        if (isAnswer(request)) {
            answerQuestion(test, request.questionId(), request.answer(), draft);
        } else if (isTypeChoice(request)) {
            chooseType(test, request.chosenType());
        } else if (isMajorChoice(request)) {
            chooseMajor(test, request.chosenMajor());
        } else {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return AnswerResponse.from(currentState(test));
    }

    private static boolean isAnswer(AnswerRequest request) {
        return request.questionId() != null
                && request.answer() != null
                && request.chosenType() == null
                && request.chosenMajor() == null;
    }

    private static boolean isTypeChoice(AnswerRequest request) {
        return request.questionId() == null
                && request.answer() == null
                && request.chosenType() != null
                && request.chosenMajor() == null;
    }

    private static boolean isMajorChoice(AnswerRequest request) {
        return request.questionId() == null
                && request.answer() == null
                && request.chosenType() == null
                && request.chosenMajor() != null;
    }

    private void answerQuestion(
            AptitudeTest test, Long questionId, Integer answer, AiDraft<AiQuestionRequest> draft) {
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
        test.clearChosenMajor();
        askNext(test, questions, draft);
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
        askMajorQuestion(test, questions, null);
    }

    private void chooseMajor(AptitudeTest test, String majorId) {
        if (majorId.equals(test.getChosenMajorId())) {
            // 같은 선택을 다시 보낸 요청이다.
            return;
        }
        if (resultRepository.existsByTestId(test.getId())) {
            throw new BusinessException(ErrorCode.TEST_ALREADY_COMPLETED);
        }
        boolean candidate =
                scoreCalculator.findChoices(findQuestions(test).majorAnswers()).stream()
                        .anyMatch(score -> score.majorId().equals(majorId));
        if (!candidate) {
            throw new BusinessException(ErrorCode.MAJOR_CHOICE_NOT_ALLOWED);
        }
        test.chooseMajor(majorId);
    }

    /** 답하지 않은 문항이 없으면 다음 문항을 낸다. 동점이거나 검사가 끝났으면 내지 않는다. */
    private void askNext(
            AptitudeTest test, TestQuestions questions, AiDraft<AiQuestionRequest> draft) {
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
            askMajorQuestion(test, questions, draft);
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

    private void askMajorQuestion(
            AptitudeTest test, TestQuestions asked, AiDraft<AiQuestionRequest> draft) {
        TestQuestion next = majorQuestionSelector.selectNext(test, asked);
        // AI를 기다리는 동안 다른 답이 바뀌었으면 만들어 둔 문항을 버리고 기본 문항을 낸다.
        if (draft != null && aiRequest(next.getMajor(), asked).filter(draft::matches).isPresent()) {
            next = TestQuestion.fromAi(test, asked.nextNumber(), next.getMajor(), draft.text());
        }
        testQuestionRepository.save(next);
    }

    /** 전공마다 첫 문항은 기본 문항으로 내고, 그 답을 바탕으로 두 번째부터 AI 문항을 낸다. */
    private Optional<AiQuestionRequest> aiRequest(Major major, TestQuestions asked) {
        if (major.getDescription() == null || !asked.hasAnswered(major)) {
            return Optional.empty();
        }
        // 설명이 없는 전공은 AI 서버가 받지 않으므로 비교하지 않는다.
        Major rival =
                scoreCalculator
                        .findRival(asked.majorAnswers(), major.getId())
                        .flatMap(asked::findMajor)
                        .filter(found -> found.getDescription() != null)
                        .orElse(null);
        return Optional.of(AiQuestionRequest.of(major, asked, rival));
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
                finished,
                majorChoice(test, questions));
    }

    private MajorChoice majorChoice(AptitudeTest test, TestQuestions questions) {
        List<Candidate> candidates =
                scoreCalculator.findChoices(questions.majorAnswers()).stream()
                        .flatMap(score -> questions.findMajor(score.majorId()).stream())
                        .map(Candidate::from)
                        .toList();
        // 결과가 나온 뒤에는 고를 수 없으므로 후보를 주지 않는다.
        if (candidates.isEmpty() || resultRepository.existsByTestId(test.getId())) {
            return null;
        }
        return new MajorChoice(candidates, test.getChosenMajorId());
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
