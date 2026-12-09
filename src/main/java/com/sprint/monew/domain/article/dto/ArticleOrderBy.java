package com.sprint.monew.domain.article.dto;

/**
 * 기사 정렬 기준. 엔티티 필드 이름, 프론트 쿼리 파라미터 값과 똑같이 맞췄다.
 */
public enum ArticleOrderBy {
    publishDate,
    commentCount,
    viewCount
}
