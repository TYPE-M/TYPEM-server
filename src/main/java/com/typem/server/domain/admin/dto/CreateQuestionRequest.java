package com.typem.server.domain.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateQuestionRequest(
        @NotBlank String majorId, @NotBlank @Size(max = 255) String text) {}
