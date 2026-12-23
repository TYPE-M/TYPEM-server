package com.typem.server.domain.ai.dto;

/**
 * AI가 미리 만들어 둔 문장. AI를 기다리는 동안 답이 바뀌었을 수 있어, 저장할 때 요청이 그대로인지 확인하고 쓴다.
 *
 * @param <T> 이 문장을 만들 때 보낸 요청
 */
public record AiDraft<T>(T request, String text) {

    /** 지금 상태로 만든 요청과 같을 때만 쓸 수 있다. */
    public boolean matches(T current) {
        return request.equals(current);
    }
}
