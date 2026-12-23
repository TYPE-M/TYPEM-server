package com.typem.server.domain.admin.dto;

import com.typem.server.domain.major.entity.Track;
import com.typem.server.domain.test.entity.Question;

/** 문항 하나. 성향 문항은 majorId가 null이다. */
public record AdminQuestionResponse(
        String questionId,
        Track track,
        String majorId,
        String text,
        int sortOrder,
        boolean active) {

    public static AdminQuestionResponse from(Question question) {
        return new AdminQuestionResponse(
                question.getId(),
                question.getTrack(),
                question.isTypeQuestion() ? null : question.getMajor().getId(),
                question.getText(),
                question.getSortOrder(),
                question.isActive());
    }
}
