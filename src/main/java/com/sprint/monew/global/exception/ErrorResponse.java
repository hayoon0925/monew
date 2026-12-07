package com.sprint.monew.global.exception;

import java.time.Instant;
import java.util.Map;

/**
 * 모든 에러 응답의 공통 형태.
 */
public record ErrorResponse(
    Instant timestamp,
    int status,
    String code,
    String message,
    Map<String, Object> details
) {

    public static ErrorResponse of(ErrorCode errorCode, Map<String, Object> details) {
        return new ErrorResponse(
            Instant.now(),
            errorCode.getStatus().value(),
            errorCode.name(),
            errorCode.getMessage(),
            details
        );
    }

    public static ErrorResponse of(ErrorCode errorCode) {
        return of(errorCode, Map.of());
    }
}
