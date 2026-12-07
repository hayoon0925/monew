package com.sprint.monew.global.constant;

/**
 * 컨트롤러에서 반복 사용하는 헤더 이름.
 * 사용 예: @RequestHeader(HeaderConstants.REQUEST_USER_ID) UUID requestUserId
 */
public final class HeaderConstants {

    public static final String REQUEST_USER_ID = "Monew-Request-User-ID";
    public static final String REQUEST_ID = "Monew-Request-ID";

    private HeaderConstants() {
    }
}
