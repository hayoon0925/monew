package com.sprint.monew.domain.article.repository;

import com.sprint.monew.domain.article.entity.Article;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArticleRepository extends JpaRepository<Article, UUID>, ArticleRepositoryCustom {

    /** 수집한 URL 중 이미 저장된 것만 한 번에 조회 (기사마다 exists 쿼리를 날리지 않기 위해) */
    @Query("select a.sourceUrl from Article a where a.sourceUrl in :urls")
    Set<String> findExistingSourceUrls(@Param("urls") Collection<String> urls);

    /** 논리 삭제되지 않은 기사만 */
    Optional<Article> findByIdAndDeletedAtIsNull(UUID id);
}
