package com.sprint.monew.domain.article.repository;

import com.sprint.monew.domain.article.entity.ArticleView;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArticleViewRepository extends JpaRepository<ArticleView, UUID> {

    Optional<ArticleView> findByArticleIdAndUserId(UUID articleId, UUID userId);

    boolean existsByArticleIdAndUserId(UUID articleId, UUID userId);

    /** 목록 조회 시 "내가 본 기사인지"를 한 번의 쿼리로 확인 */
    @Query("select v.article.id from ArticleView v "
        + "where v.user.id = :userId and v.article.id in :articleIds")
    Set<UUID> findViewedArticleIds(@Param("userId") UUID userId,
        @Param("articleIds") Collection<UUID> articleIds);
}
