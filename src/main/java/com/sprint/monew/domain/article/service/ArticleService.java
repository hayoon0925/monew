package com.sprint.monew.domain.article.service;

import com.sprint.monew.domain.article.dto.ArticleDto;
import com.sprint.monew.domain.article.dto.ArticleOrderBy;
import com.sprint.monew.domain.article.dto.ArticleSearchCondition;
import com.sprint.monew.domain.article.dto.ArticleViewDto;
import com.sprint.monew.domain.article.entity.Article;
import com.sprint.monew.domain.article.entity.ArticleSource;
import com.sprint.monew.domain.article.entity.ArticleView;
import com.sprint.monew.domain.article.repository.ArticleRepository;
import com.sprint.monew.domain.article.repository.ArticleViewRepository;
import com.sprint.monew.domain.user.entity.User;
import com.sprint.monew.domain.user.repository.UserRepository;
import com.sprint.monew.global.dto.CursorPageResponse;
import com.sprint.monew.global.exception.ErrorCode;
import com.sprint.monew.global.exception.MonewException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final ArticleViewRepository articleViewRepository;
    private final UserRepository userRepository;

    public CursorPageResponse<ArticleDto> search(ArticleSearchCondition condition, UUID requestUserId) {
        List<Article> fetched = articleRepository.searchByCursor(condition);

        boolean hasNext = fetched.size() > condition.limit();
        List<Article> page = hasNext ? fetched.subList(0, condition.limit()) : fetched;

        Set<UUID> viewedIds = page.isEmpty() ? Set.of()
            : articleViewRepository.findViewedArticleIds(
                requestUserId, page.stream().map(Article::getId).toList());

        List<ArticleDto> content = page.stream()
            .map(a -> ArticleDto.of(a, viewedIds.contains(a.getId())))
            .toList();

        Article last = hasNext ? page.get(page.size() - 1) : null;
        return new CursorPageResponse<>(
            content,
            last == null ? null : cursorValue(last, condition.orderBy()),
            last == null ? null : last.getCreatedAt(),
            content.size(),
            articleRepository.countByCondition(condition),
            hasNext
        );
    }

    public ArticleDto getArticle(UUID articleId, UUID requestUserId) {
        Article article = getActiveArticle(articleId);
        boolean viewed = articleViewRepository.existsByArticleIdAndUserId(articleId, requestUserId);
        return ArticleDto.of(article, viewed);
    }

    /**
     * 조회 기록 등록. 처음 본 기사일 때만 기록을 만들고 조회 수를 1 올린다.
     * 이미 본 기사면 기존 기록을 그대로 돌려준다 (새로고침해도 조회 수가 늘지 않음).
     */
    @Transactional
    public ArticleViewDto registerView(UUID articleId, UUID userId) {
        Article article = getActiveArticle(articleId);
        Optional<ArticleView> existing = articleViewRepository.findByArticleIdAndUserId(articleId, userId);
        if (existing.isPresent()) {
            return ArticleViewDto.from(existing.get());
        }
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
            .orElseThrow(() -> new MonewException(ErrorCode.USER_NOT_FOUND).addDetail("userId", userId));

        ArticleView view = articleViewRepository.save(new ArticleView(article, user));
        article.increaseViewCount();
        return ArticleViewDto.from(view);
    }

    public List<ArticleSource> getSources() {
        return Arrays.asList(ArticleSource.values());
    }

    @Transactional
    public void softDelete(UUID articleId) {
        getActiveArticle(articleId).softDelete();
        log.info("기사 논리 삭제: articleId={}", articleId);
    }

    /** 물리 삭제: 조회 기록, 댓글, 관심사 연결은 함께 삭제된다 (DB CASCADE) */
    @Transactional
    public void hardDelete(UUID articleId) {
        Article article = articleRepository.findById(articleId)
            .orElseThrow(() -> articleNotFound(articleId));
        articleRepository.delete(article);
        log.info("기사 물리 삭제: articleId={}", articleId);
    }

    private Article getActiveArticle(UUID articleId) {
        return articleRepository.findByIdAndDeletedAtIsNull(articleId)
            .orElseThrow(() -> articleNotFound(articleId));
    }

    private MonewException articleNotFound(UUID articleId) {
        return new MonewException(ErrorCode.ARTICLE_NOT_FOUND).addDetail("articleId", articleId);
    }

    private String cursorValue(Article a, ArticleOrderBy orderBy) {
        return switch (orderBy) {
            case publishDate -> a.getPublishDate().toString();
            case commentCount -> String.valueOf(a.getCommentCount());
            case viewCount -> String.valueOf(a.getViewCount());
        };
    }
}
