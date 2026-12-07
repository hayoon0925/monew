package com.sprint.monew.global.exception;

import java.util.HashMap;
import java.util.Map;
import lombok.Getter;

/**
 * 서비스 공통 커스텀 예외.
 * 사용 예: throw new MonewException(ErrorCode.USER_NOT_FOUND).addDetail("userId", userId);
 * 도메인별로 더 구체적인 예외가 필요하면 이 클래스를 상속한다 (예: UserNotFoundException).
 */
@Getter
public class MonewException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Map<String, Object> details = new HashMap<>();

    public MonewException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public MonewException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
    }

    public MonewException addDetail(String key, Object value) {
        details.put(key, value);
        return this;
    }
}
