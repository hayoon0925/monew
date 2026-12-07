package com.sprint.monew.global.dto;

import java.time.Instant;
import java.util.List;

/**
 * 커서 기반 페이지 응답. 명세서의 CursorPageResponseXxxDto 4종(관심사, 댓글, 기사, 알림)을 하나의 제네릭으로 처리.
 *
 * @param content       페이지 내용
 * @param nextCursor    다음 페이지 커서 (정렬 기준 값. 예: 이름, 구독자 수, 발행일)
 * @param nextAfter     보조 커서: 마지막 요소의 createdAt (정렬 값이 같을 때 순서를 가르는 기준)
 * @param size          이번 페이지 크기
 * @param totalElements 조건에 맞는 전체 개수
 * @param hasNext       다음 페이지 여부
 */
public record CursorPageResponse<T>(
    List<T> content,
    String nextCursor,
    Instant nextAfter,
    int size,
    long totalElements,
    boolean hasNext
) {
}
