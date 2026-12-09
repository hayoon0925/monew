package com.sprint.monew.domain.article.repository;

import com.sprint.monew.domain.article.dto.ArticleSearchCondition;
import com.sprint.monew.domain.article.entity.Article;
import java.util.List;

public interface ArticleRepositoryCustom {

    /** 조건에 맞는 기사를 limit + 1개 조회 (1개 더 가져와서 다음 페이지 여부 판단) */
    List<Article> searchByCursor(ArticleSearchCondition condition);

    /** 커서를 뺀 나머지 필터 조건에 맞는 전체 개수 */
    long countByCondition(ArticleSearchCondition condition);
}
