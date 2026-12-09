package com.sprint.monew.domain.article.collector;

import com.sprint.monew.domain.article.entity.ArticleSource;
import java.util.Collection;
import java.util.List;

/**
 * 기사 수집기 공통 인터페이스.
 * 출처가 늘어나도 이 인터페이스만 구현해서 Bean으로 등록하면 수집 서비스가 자동으로 사용한다.
 */
public interface ArticleCollector {

    ArticleSource source();

    /** 키워드와 관련된 기사를 수집한다. 실패하면 예외를 던지고, 수집 서비스가 이 출처만 건너뛴다. */
    List<CollectedArticle> collect(Collection<String> keywords);
}
