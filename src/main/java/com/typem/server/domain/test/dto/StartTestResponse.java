package com.typem.server.domain.test.dto;

import com.typem.server.domain.test.dto.TestState.Progress;
import com.typem.server.domain.test.dto.TestState.QuestionItem;
import com.typem.server.domain.test.entity.TestPhase;

public record StartTestResponse(
        String testId, TestPhase phase, Progress progress, QuestionItem question) {

    public static StartTestResponse from(TestState state) {
        return new StartTestResponse(
                state.testId(), state.phase(), state.progress(), state.question());
    }
}
