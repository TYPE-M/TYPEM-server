package com.typem.server.global.exception;

import lombok.Getter;

/** 서비스에서 던지는 예외. GlobalExceptionHandler가 에러 응답으로 바꾼다. */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
