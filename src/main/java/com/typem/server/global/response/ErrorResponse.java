package com.typem.server.global.response;

import com.typem.server.global.exception.ErrorCode;
import java.util.List;

/** 모든 에러가 공통으로 쓰는 응답. errors는 입력값 검증에 실패했을 때만 채워진다. */
public record ErrorResponse(int status, String code, String message, List<FieldError> errors) {

    public record FieldError(String field, String reason) {}

    public static ErrorResponse of(ErrorCode errorCode) {
        return of(errorCode, List.of());
    }

    public static ErrorResponse of(ErrorCode errorCode, List<FieldError> errors) {
        return new ErrorResponse(
                errorCode.getStatus().value(), errorCode.name(), errorCode.getMessage(), errors);
    }
}
