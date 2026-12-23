package com.typem.server.domain.admin.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 보낸 값만 바꾼다. null은 보내지 않은 것으로 본다. */
public record UpdateQuestionRequest(
        @Size(max = 255) @Pattern(regexp = "(?s).*\\S.*", message = "공백일 수 없습니다") String text,
        Boolean active) {

    public boolean hasNoChange() {
        return text == null && active == null;
    }
}
