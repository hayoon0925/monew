package com.sprint.monew.domain.interest.dto;

/**
 * 관심사 정렬 기준. 프론트가 보내는 쿼리 파라미터 값(name, subscriberCount)과 이름을 똑같이 맞췄다.
 * (Spring이 문자열을 enum으로 바꿀 때 이름이 정확히 같아야 하므로 소문자로 시작)
 */
public enum InterestOrderBy {
    name,
    subscriberCount
}
