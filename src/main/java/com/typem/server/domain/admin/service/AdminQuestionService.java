package com.typem.server.domain.admin.service;

import com.typem.server.domain.admin.dto.AdminQuestionListResponse;
import com.typem.server.domain.admin.dto.AdminQuestionResponse;
import com.typem.server.domain.admin.dto.CreateQuestionRequest;
import com.typem.server.domain.admin.dto.UpdateQuestionRequest;
import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.major.repository.MajorRepository;
import com.typem.server.domain.test.entity.Question;
import com.typem.server.domain.test.repository.QuestionRepository;
import com.typem.server.domain.test.service.ScoreCalculator;
import com.typem.server.global.exception.BusinessException;
import com.typem.server.global.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminQuestionService {

    private final QuestionRepository questionRepository;
    private final MajorRepository majorRepository;

    /** 조건이 null이면 거르지 않는다. */
    @Transactional(readOnly = true)
    public AdminQuestionListResponse getQuestions(Track track, String majorId, Boolean active) {
        return AdminQuestionListResponse.from(questionRepository.search(track, majorId, active));
    }

    /** 전공의 맨 뒤에 문항을 추가한다. 순서와 id가 겹치지 않도록 전공을 잠근다. */
    public AdminQuestionResponse create(CreateQuestionRequest request) {
        Major major =
                majorRepository
                        .findByIdForUpdate(request.majorId())
                        .orElseThrow(() -> new BusinessException(ErrorCode.MAJOR_NOT_FOUND));
        int sortOrder = questionRepository.findLastSortOrder(major.getId()) + 1;
        Question question =
                Question.create(major.getId() + "-" + sortOrder, major, request.text(), sortOrder);
        return AdminQuestionResponse.from(questionRepository.save(question));
    }

    public AdminQuestionResponse update(String questionId, UpdateQuestionRequest request) {
        if (request.hasNoChange()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        Question question = findForUpdate(questionId);
        if (request.active() != null && request.active() != question.isActive()) {
            if (!request.active()) {
                validateRemovable(question);
            }
            question.changeActive(request.active());
        }
        if (request.text() != null) {
            question.changeText(request.text());
        }
        return AdminQuestionResponse.from(question);
    }

    /** 새 검사와 관리자 조회에서 뺀다. 이미 낸 검사와 결과는 그대로 둔다. */
    public void delete(String questionId) {
        Question question = findForUpdate(questionId);
        if (question.isTypeQuestion()) {
            throw new BusinessException(ErrorCode.TYPE_QUESTION_LOCKED);
        }
        // 꺼진 문항은 새 검사에 나오지 않아 지워도 개수가 줄지 않는다.
        if (question.isActive()) {
            validateRemovable(question);
        }
        question.delete();
    }

    private Question findForUpdate(String questionId) {
        return questionRepository
                .findByIdForUpdate(questionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_NOT_FOUND));
    }

    /** 끄거나 지우려는 활성 문항이 없어도 검사를 끝까지 할 수 있어야 한다. */
    private void validateRemovable(Question question) {
        if (question.isTypeQuestion()) {
            throw new BusinessException(ErrorCode.TYPE_QUESTION_LOCKED);
        }
        // 다른 문항을 동시에 끄거나 지우는 요청과 겹치지 않게 잠근 뒤에 센다.
        majorRepository.findAllByTrackForUpdate(question.getTrack());
        List<Question> remaining =
                questionRepository.findMajorQuestions(question.getTrack()).stream()
                        .filter(other -> !other.getId().equals(question.getId()))
                        .toList();
        long remainingInMajor =
                remaining.stream()
                        .filter(other ->
                                other.getMajor().getId().equals(question.getMajor().getId()))
                        .count();
        if (remaining.size() < ScoreCalculator.MAX_MAJOR_QUESTIONS
                || remainingInMajor < ScoreCalculator.MIN_ANSWERS_TO_SCORE) {
            throw new BusinessException(ErrorCode.NOT_ENOUGH_QUESTIONS);
        }
    }
}
