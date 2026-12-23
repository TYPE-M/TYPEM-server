package com.typem.server.domain.test.service;

import com.typem.server.domain.ai.dto.AiDraft;
import com.typem.server.domain.ai.dto.AiQuestionRequest;
import com.typem.server.domain.ai.dto.AiReasonRequest;
import com.typem.server.domain.ai.service.AiClient;
import com.typem.server.domain.result.dto.ResultResponse;
import com.typem.server.domain.result.service.ResultService;
import com.typem.server.domain.test.dto.AnswerRequest;
import com.typem.server.domain.test.dto.AnswerResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 답 저장과 검사 완료에 AI 문장을 붙인다.
 *
 * <p>AI를 기다리는 동안 DB 연결과 검사 잠금을 잡고 있지 않도록 트랜잭션을 걸지 않는다. 필요한 요청을 먼저 만들고(읽기), AI를 부른 뒤, 저장한다(쓰기).
 */
@Service
@RequiredArgsConstructor
public class TestProgressService {

    private final TestService testService;
    private final ResultService resultService;
    private final AiClient aiClient;

    public AnswerResponse answer(String testId, AnswerRequest request) {
        return testService.answer(testId, request, draftQuestion(testId, request));
    }

    public ResultResponse complete(String testId, Long userId) {
        return resultService.complete(testId, userId, draftReason(testId));
    }

    /** AI를 쓸 수 없거나 AI 문항을 낼 차례가 아니면 null이다. */
    private AiDraft<AiQuestionRequest> draftQuestion(String testId, AnswerRequest request) {
        if (!aiClient.isEnabled()) {
            return null;
        }
        return testService
                .findNextAiQuestion(testId, request)
                .flatMap(ai -> aiClient.writeQuestion(ai).map(text -> new AiDraft<>(ai, text)))
                .orElse(null);
    }

    private AiDraft<AiReasonRequest> draftReason(String testId) {
        if (!aiClient.isEnabled()) {
            return null;
        }
        return resultService
                .findAiReason(testId)
                .flatMap(ai -> aiClient.writeReason(ai).map(text -> new AiDraft<>(ai, text)))
                .orElse(null);
    }
}
