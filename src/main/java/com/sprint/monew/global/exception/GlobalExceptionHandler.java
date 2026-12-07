package com.sprint.monew.global.exception;

import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 서비스에서 직접 던진 커스텀 예외 */
    @ExceptionHandler(MonewException.class)
    public ResponseEntity<ErrorResponse> handleMonewException(MonewException e) {
        ErrorCode errorCode = e.getErrorCode();
        if (errorCode.getStatus().is5xxServerError()) {
            log.error("[MonewException] code={}, details={}", errorCode, e.getDetails(), e);
        } else {
            log.warn("[MonewException] code={}, details={}", errorCode, e.getDetails());
        }
        return ResponseEntity.status(errorCode.getStatus())
            .body(ErrorResponse.of(errorCode, e.getDetails()));
    }

    /** @Valid 요청 바디 검증 실패 → 400 + 어떤 필드가 왜 틀렸는지 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
        Map<String, Object> details = new HashMap<>();
        e.getBindingResult().getFieldErrors()
            .forEach(err -> details.put(err.getField(), err.getDefaultMessage()));
        log.warn("[Validation] {}", details);
        return badRequest(ErrorCode.INVALID_INPUT, details);
    }

    /** @RequestParam, @PathVariable 등 메서드 파라미터 검증 실패 */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException e) {
        log.warn("[Validation] {}", e.getMessage());
        return badRequest(ErrorCode.INVALID_INPUT, Map.of());
    }

    /** UUID 형식이 아니거나 enum(orderBy, direction)에 없는 값 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        log.warn("[TypeMismatch] {}={}", e.getName(), e.getValue());
        return badRequest(ErrorCode.INVALID_INPUT, Map.of(e.getName(), String.valueOf(e.getValue())));
    }

    /** 필수 쿼리 파라미터 누락 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParam(MissingServletRequestParameterException e) {
        log.warn("[MissingParam] {}", e.getParameterName());
        return badRequest(ErrorCode.INVALID_INPUT, Map.of(e.getParameterName(), "필수 파라미터입니다."));
    }

    /** Monew-Request-User-ID 헤더 누락 */
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> handleMissingHeader(MissingRequestHeaderException e) {
        log.warn("[MissingHeader] {}", e.getHeaderName());
        return badRequest(ErrorCode.MISSING_REQUEST_HEADER, Map.of("header", e.getHeaderName()));
    }

    /** JSON 형식이 깨진 요청 바디 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException e) {
        log.warn("[NotReadable] {}", e.getMessage());
        return badRequest(ErrorCode.INVALID_INPUT, Map.of());
    }

    /** 위에서 못 잡은 모든 예외 → 500 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception e) {
        log.error("[UnhandledException]", e);
        return ResponseEntity.internalServerError()
            .body(ErrorResponse.of(ErrorCode.INTERNAL_SERVER_ERROR));
    }

    private ResponseEntity<ErrorResponse> badRequest(ErrorCode errorCode, Map<String, Object> details) {
        return ResponseEntity.badRequest().body(ErrorResponse.of(errorCode, details));
    }
}
