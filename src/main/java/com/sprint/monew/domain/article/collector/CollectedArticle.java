package com.sprint.monew.domain.article.collector;

import com.sprint.monew.domain.article.entity.ArticleSource;
import java.time.Instant;

/**
 * 외부(Naver, RSS)에서 가져온 기사 한 건. 아직 DB에 저장되기 전 상태.
 *
 * @param searchKeyword 이 기사를 찾을 때 쓴 키워드 (Naver는 검색어, RSS는 제목/요약에서 발견된 키워드)
 */
public record CollectedArticle(
    ArticleSource source,
    String sourceUrl,
    String title,
    Instant publishDate,
    String summary,
    String searchKeyword
) {
}
