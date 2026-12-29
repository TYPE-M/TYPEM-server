package com.typem.server.domain.result.service;

import com.typem.server.domain.ai.dto.AiDraft;
import com.typem.server.domain.ai.dto.AiReasonRequest;
import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.result.dto.MyResultsResponse;
import com.typem.server.domain.result.dto.ResultResponse;
import com.typem.server.domain.result.entity.Result;
import com.typem.server.domain.result.entity.ResultScore;
import com.typem.server.domain.result.repository.ResultRepository;
import com.typem.server.domain.test.entity.AptitudeTest;
import com.typem.server.domain.test.entity.TestQuestion;
import com.typem.server.domain.test.repository.AptitudeTestRepository;
import com.typem.server.domain.test.repository.TestQuestionRepository;
import com.typem.server.domain.test.service.ScoreCalculator;
import com.typem.server.domain.test.service.ScoreCalculator.MajorScore;
import com.typem.server.domain.test.service.TestQuestions;
import com.typem.server.domain.user.repository.UserRepository;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ResultService {

    private final ResultRepository resultRepository;
    private final AptitudeTestRepository testRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final UserRepository userRepository;
    private final ScoreCalculator scoreCalculator;
    private final ReasonWriter reasonWriter;
    private final Clock clock;

    /**
     * 추천 이유를 AI로 쓸 수 있으면 AI 서버에 보낼 요청을 준다. 저장하지는 않는다.
     *
     * <p>이미 결과가 있거나 끝나지 않은 검사면 비어 있다. 에러는 {@link #complete}가 준다.
     */
    @Transactional(readOnly = true)
    public Optional<AiReasonRequest> findAiReason(String testId) {
        AptitudeTest test = testRepository.findById(testId).orElse(null);
        if (test == null || resultRepository.existsByTestId(testId)) {
            return Optional.empty();
        }
        TestQuestions questions = findQuestions(testId);
        if (!scoreCalculator.isFinished(questions.majorAnswers())) {
            return Optional.empty();
        }
        String topId =
                scoreCalculator
                        .rankResult(questions.majorAnswers(), test.getChosenMajorId())
                        .getFirst()
                        .majorId();
        return aiRequest(findMajors(questions).get(topId), questions);
    }

    public ResultResponse complete(String testId, Long userId) {
        return complete(testId, userId, null);
    }

    /**
     * 결과를 만든다. 이미 있으면 그 결과를 준다.
     *
     * @param userId 로그인하지 않았으면 null
     * @param draft AI가 미리 쓴 추천 이유. 없으면 null이고 기본 문구를 쓴다.
     */
    public ResultResponse complete(String testId, Long userId, AiDraft<AiReasonRequest> draft) {
        AptitudeTest test =
                testRepository
                        .findByIdForUpdate(testId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.TEST_NOT_FOUND));
        Result result =
                resultRepository
                        .findWithScoresByTestId(test.getId())
                        .orElseGet(() -> resultRepository.save(createResult(test, draft)));
        if (userId != null) {
            assignOwner(userId, List.of(testId));
        }
        return ResultResponse.from(result);
    }

    /**
     * 결과를 준다. 추천 이유에는 고른 답이 드러나므로 주인에게만 준다.
     *
     * @param userId 로그인하지 않았으면 null
     */
    @Transactional(readOnly = true)
    public ResultResponse getResult(String resultId, Long userId) {
        Result result =
                resultRepository
                        .findWithScoresById(resultId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.RESULT_NOT_FOUND));
        return result.isOwnedBy(userId)
                ? ResultResponse.from(result)
                : ResultResponse.withoutReason(result);
    }

    @Transactional(readOnly = true)
    public MyResultsResponse getMyResults(Long userId) {
        return MyResultsResponse.from(resultRepository.findAllWithScoresByUserId(userId));
    }

    /** 검사까지 지운다. 결과만 지우면 완료를 다시 호출했을 때 결과가 또 생긴다. */
    public void deleteMyResult(Long userId, String resultId) {
        // 답 저장, 완료와 같은 순서로 검사를 먼저 잠근다. 검사가 없으면 다른 요청이 먼저 지운 것이다.
        AptitudeTest test =
                resultRepository
                        .findTestIdByIdAndUserId(resultId, userId)
                        .flatMap(testRepository::findByIdForUpdate)
                        .orElseThrow(() -> new BusinessException(ErrorCode.RESULT_NOT_FOUND));
        resultRepository.deleteById(resultId);
        resultRepository.flush();
        testQuestionRepository.deleteAllInTest(test.getId());
        testRepository.delete(test);
    }

    /** 로그인 전에 한 검사의 결과를 사용자에게 연결한다. 옮길 수 없는 검사는 건너뛴다. */
    public void claimResults(Long userId, Collection<String> testIds) {
        List<String> ids = testIds.stream().filter(Objects::nonNull).toList();
        if (!ids.isEmpty()) {
            assignOwner(userId, ids);
        }
    }

    private void assignOwner(Long userId, List<String> testIds) {
        resultRepository.assignOwner(
                userRepository.getReferenceById(userId), testIds, LocalDateTime.now(clock));
    }

    private Result createResult(AptitudeTest test, AiDraft<AiReasonRequest> draft) {
        TestQuestions questions = findQuestions(test.getId());
        if (!scoreCalculator.isFinished(questions.majorAnswers())) {
            throw new BusinessException(ErrorCode.TEST_NOT_FINISHED);
        }
        Map<String, Major> majors = findMajors(questions);

        List<ResultScore> scores = new ArrayList<>();
        for (MajorScore score :
                scoreCalculator.rankResult(questions.majorAnswers(), test.getChosenMajorId())) {
            scores.add(
                    new ResultScore(majors.get(score.majorId()), score.fit(), scores.size() + 1));
        }
        Major top = scores.getFirst().getMajor();
        boolean chosen = top.getId().equals(test.getChosenMajorId());
        return Result.create(test, scores, writeReason(top, questions, draft, chosen));
    }

    private String writeReason(
            Major top, TestQuestions questions, AiDraft<AiReasonRequest> draft, boolean chosen) {
        // AI를 기다리는 동안 답이나 고른 전공이 바뀌었으면 만들어 둔 이유를 버린다.
        if (draft != null && aiRequest(top, questions).filter(draft::matches).isPresent()) {
            return draft.text();
        }
        return reasonWriter.write(top, questions.answeredMajorQuestions(), chosen);
    }

    private static Optional<AiReasonRequest> aiRequest(Major top, TestQuestions questions) {
        return top.getDescription() == null
                ? Optional.empty()
                : Optional.of(AiReasonRequest.of(top, questions));
    }

    private TestQuestions findQuestions(String testId) {
        return new TestQuestions(testQuestionRepository.findAllInTest(testId));
    }

    private static Map<String, Major> findMajors(TestQuestions questions) {
        return questions.answeredMajorQuestions().stream()
                .map(TestQuestion::getMajor)
                .collect(Collectors.toMap(Major::getId, major -> major, (first, second) -> first));
    }
}
