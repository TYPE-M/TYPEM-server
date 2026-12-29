package com.typem.server.domain.test.dto;

import com.typem.server.domain.test.dto.TestState.MajorChoice;
import com.typem.server.domain.test.dto.TestState.Progress;
import com.typem.server.domain.test.dto.TestState.QuestionItem;
import com.typem.server.domain.test.dto.TestState.TypeResult;
import com.typem.server.domain.test.entity.TestPhase;

public record AnswerResponse(
        TestPhase phase,
        Progress progress,
        QuestionItem question,
        TypeResult typeResult,
        boolean finished,
        MajorChoice majorChoice) {

    public static AnswerResponse from(TestState state) {
        return new AnswerResponse(
                state.phase(),
                state.progress(),
                state.question(),
                state.typeResult(),
                state.finished(),
                state.majorChoice());
    }
}
