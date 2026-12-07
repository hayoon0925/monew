package com.sprint.monew.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * 서비스 전체 에러 코드. API 명세서의 응답 코드(400/401/403/404/409/500)에 맞춰 정의.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
    INVALID_SORT_PARAMETER(HttpStatus.BAD_REQUEST, "정렬 기준이 올바르지 않습니다."),
    INVALID_CURSOR(HttpStatus.BAD_REQUEST, "커서 값이 올바르지 않습니다."),
    MISSING_REQUEST_HEADER(HttpStatus.BAD_REQUEST, "필수 요청 헤더가 없습니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),

    // 사용자
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자 정보가 없습니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 일치하지 않습니다."),
    USER_FORBIDDEN(HttpStatus.FORBIDDEN, "권한이 없습니다."),

    // 관심사
    INTEREST_NOT_FOUND(HttpStatus.NOT_FOUND, "관심사 정보가 없습니다."),
    SIMILAR_INTEREST_EXISTS(HttpStatus.CONFLICT, "유사한 관심사가 이미 존재합니다."),
    ALREADY_SUBSCRIBED(HttpStatus.CONFLICT, "이미 구독한 관심사입니다."),
    SUBSCRIPTION_NOT_FOUND(HttpStatus.NOT_FOUND, "구독 정보가 없습니다."),

    // 기사
    ARTICLE_NOT_FOUND(HttpStatus.NOT_FOUND, "뉴스 기사 정보가 없습니다."),

    // 댓글
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "댓글 정보가 없습니다."),
    COMMENT_FORBIDDEN(HttpStatus.FORBIDDEN, "댓글 수정 권한이 없습니다."),
    ALREADY_LIKED(HttpStatus.CONFLICT, "이미 좋아요한 댓글입니다."),
    COMMENT_LIKE_NOT_FOUND(HttpStatus.NOT_FOUND, "좋아요 정보가 없습니다."),

    // 알림
    NOTIFICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "알림 정보가 없습니다."),

    // 백업/복구
    BACKUP_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업에 실패했습니다."),
    RESTORE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "복구에 실패했습니다.");

    private final HttpStatus status;
    private final String message;
}
