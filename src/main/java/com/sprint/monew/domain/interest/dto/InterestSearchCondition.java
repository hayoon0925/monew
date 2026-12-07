package com.sprint.monew.domain.interest.dto;

import java.time.Instant;
import org.springframework.data.domain.Sort;

/**
 * 관심사 목록 조회 조건.
 *
 * @param keyword   관심사 이름 또는 키워드 검색어 (부분 일치)
 * @param orderBy   정렬 기준
 * @param direction 정렬 방향
 * @param cursor    이전 페이지 마지막 요소의 정렬 값 (이름 또는 구독자 수)
 * @param after     이전 페이지 마지막 요소의 createdAt (정렬 값이 같을 때 순서 결정)
 * @param limit     페이지 크기
 */
public record InterestSearchCondition(
    String keyword,
    InterestOrderBy orderBy,
    Sort.Direction direction,
    String cursor,
    Instant after,
    int limit
) {
}
