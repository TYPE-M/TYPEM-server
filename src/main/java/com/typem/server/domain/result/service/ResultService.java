package com.typem.server.domain.result.service;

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
import java.util.List;
import java.util.Map;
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
     * 결과를 만든다. 이미 있으면 그 결과를 준다.
     *
     * @param userId 로그인하지 않았으면 null
     */
    public ResultResponse complete(String testId, Long userId) {
        AptitudeTest test =
                testRepository
                        .findByIdForUpdate(testId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.TEST_NOT_FOUND));
        Result result =
                resultRepository
                        .findWithScoresByTestId(test.getId())
                        .orElseGet(() -> resultRepository.save(createResult(test)));
        if (userId != null) {
            assignOwner(userId, List.of(testId));
        }
        return ResultResponse.from(result);
    }

    @Transactional(readOnly = true)
    public ResultResponse getResult(String resultId) {
        return resultRepository
                .findWithScoresById(resultId)
                .map(ResultResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESULT_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public MyResultsResponse getMyResults(Long userId) {
        return MyResultsResponse.from(resultRepository.findAllWithScoresByUserId(userId));
    }

    private void assignOwner(Long userId, List<String> testIds) {
        resultRepository.assignOwner(
                userRepository.getReferenceById(userId), testIds, LocalDateTime.now(clock));
    }

    private Result createResult(AptitudeTest test) {
        TestQuestions questions =
                new TestQuestions(testQuestionRepository.findAllInTest(test.getId()));
        if (!scoreCalculator.isFinished(questions.majorAnswers())) {
            throw new BusinessException(ErrorCode.TEST_NOT_FINISHED);
        }
        List<TestQuestion> answered = questions.answeredMajorQuestions();
        Map<String, Major> majors =
                answered.stream()
                        .map(TestQuestion::getMajor)
                        .collect(
                                Collectors.toMap(
                                        Major::getId, major -> major, (first, second) -> first));

        List<ResultScore> scores = new ArrayList<>();
        for (MajorScore score : scoreCalculator.rankScored(questions.majorAnswers())) {
            scores.add(
                    new ResultScore(majors.get(score.majorId()), score.fit(), scores.size() + 1));
        }
        String reason = reasonWriter.write(scores.getFirst().getMajor(), answered);
        return Result.create(test, scores, reason);
    }
}
