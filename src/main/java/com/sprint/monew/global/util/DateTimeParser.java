package com.sprint.monew.global.util;

import com.sprint.monew.global.exception.ErrorCode;
import com.sprint.monew.global.exception.MonewException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/**
 * 명세서상 기사 날짜 필터(publishDateFrom/To)는 LocalDateTime이라 "2026-12-01T00:00:00"처럼
 * 시간대 없이 올 수 있다. 시간대 없는 값은 한국 시간으로 보고, "...Z"처럼 시간대가 있으면 그대로 쓴다.
 */
public final class DateTimeParser {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private DateTimeParser() {
    }

    public static Instant parseFlexible(String value, String paramName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ignored) {
            // 시간대 없는 형식이면 아래에서 다시 시도
        }
        try {
            return LocalDateTime.parse(value).atZone(KST).toInstant();
        } catch (DateTimeParseException e) {
            throw new MonewException(ErrorCode.INVALID_INPUT, e).addDetail(paramName, value);
        }
    }
}
