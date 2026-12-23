package com.typem.server.domain.test.dto;

import com.typem.server.domain.major.entity.Track;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** 문항에 답할 때는 questionId와 answer를, 동점에서 타입을 고를 때는 chosenType만 보낸다. */
public record AnswerRequest(Long questionId, @Min(1) @Max(5) Integer answer, Track chosenType) {}
