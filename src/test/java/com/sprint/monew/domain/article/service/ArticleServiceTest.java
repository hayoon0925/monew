package com.sprint.monew.domain.article.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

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
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    @Mock
    private ArticleRepository articleRepository;
    @Mock
    private ArticleViewRepository articleViewRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ArticleService articleService;

    private UUID userId;
    private UUID articleId;
    private User user;
    private Article article;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        articleId = UUID.randomUUID();
        user = withId(new User("woody@monew.com", "우디", "pw"), userId);
        article = withId(newArticle("u1", "2026-12-05T00:00:00Z"), articleId);
    }

    private static Article newArticle(String url, String date) {
        return new Article(ArticleSource.HANKYUNG, url, "제목", Instant.parse(date), "요약", List.of());
    }

    private static <T> T withId(T entity, UUID id) {
        ReflectionTestUtils.setField(entity, "id", id);
        ReflectionTestUtils.setField(entity, "createdAt", Instant.now());
        return entity;
    }

    private ArticleSearchCondition cond(ArticleOrderBy orderBy, int limit) {
        return new ArticleSearchCondition(null, null, null, null, null, orderBy, Sort.Direction.DESC,
            null, null, limit);
    }

    @Test
    @DisplayName("다음 페이지가 있으면 마지막 기사의 정렬 값으로 커서를 만든다")
    void searchHasNext() {
        Article second = withId(newArticle("u2", "2026-12-03T00:00:00Z"), UUID.randomUUID());
        Article third = withId(newArticle("u3", "2026-12-01T00:00:00Z"), UUID.randomUUID());
        given(articleRepository.searchByCursor(any())).willReturn(List.of(article, second, third));
        given(articleViewRepository.findViewedArticleIds(eq(userId), anyCollection()))
            .willReturn(Set.of(articleId));
        given(articleRepository.countByCondition(any())).willReturn(3L);

        CursorPageResponse<ArticleDto> result = articleService.search(cond(ArticleOrderBy.publishDate, 2), userId);

        assertThat(result.content()).hasSize(2);
        assertThat(result.hasNext()).isTrue();
        assertThat(result.nextCursor()).isEqualTo("2026-12-03T00:00:00Z");
        assertThat(result.nextAfter()).isEqualTo(second.getCreatedAt());
        assertThat(result.content().get(0).viewedByMe()).isTrue();
        assertThat(result.content().get(1).viewedByMe()).isFalse();
    }

    @Test
    @DisplayName("조회 수, 댓글 수 정렬이면 숫자를 커서로 쓴다")
    void cursorByCount() {
        Article second = withId(newArticle("u2", "2026-12-03T00:00:00Z"), UUID.randomUUID());
        second.increaseViewCount();
        given(articleRepository.searchByCursor(any())).willReturn(List.of(article, second, article));
        given(articleViewRepository.findViewedArticleIds(eq(userId), anyCollection())).willReturn(Set.of());
        given(articleRepository.countByCondition(any())).willReturn(3L);

        assertThat(articleService.search(cond(ArticleOrderBy.viewCount, 2), userId).nextCursor()).isEqualTo("1");
        assertThat(articleService.search(cond(ArticleOrderBy.commentCount, 2), userId).nextCursor()).isEqualTo("0");
    }

    @Test
    @DisplayName("결과가 없으면 조회 여부 쿼리를 하지 않는다")
    void searchEmpty() {
        given(articleRepository.searchByCursor(any())).willReturn(List.of());
        given(articleRepository.countByCondition(any())).willReturn(0L);

        CursorPageResponse<ArticleDto> result = articleService.search(cond(ArticleOrderBy.publishDate, 10), userId);

        assertThat(result.hasNext()).isFalse();
        assertThat(result.nextCursor()).isNull();
        then(articleViewRepository).should(never()).findViewedArticleIds(any(), any());
    }

    @Test
    @DisplayName("단건 조회 시 내가 본 기사인지 함께 알려준다")
    void getArticle() {
        given(articleRepository.findByIdAndDeletedAtIsNull(articleId)).willReturn(Optional.of(article));
        given(articleViewRepository.existsByArticleIdAndUserId(articleId, userId)).willReturn(true);

        ArticleDto result = articleService.getArticle(articleId, userId);

        assertThat(result.id()).isEqualTo(articleId);
        assertThat(result.viewedByMe()).isTrue();
    }

    @Test
    @DisplayName("삭제됐거나 없는 기사는 ARTICLE_NOT_FOUND")
    void getArticleNotFound() {
        given(articleRepository.findByIdAndDeletedAtIsNull(articleId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.getArticle(articleId, userId))
            .extracting("errorCode").isEqualTo(ErrorCode.ARTICLE_NOT_FOUND);
    }

    @Test
    @DisplayName("처음 보는 기사면 조회 기록을 만들고 조회 수가 1 늘어난다")
    void registerViewFirstTime() {
        given(articleRepository.findByIdAndDeletedAtIsNull(articleId)).willReturn(Optional.of(article));
        given(articleViewRepository.findByArticleIdAndUserId(articleId, userId)).willReturn(Optional.empty());
        given(userRepository.findByIdAndDeletedAtIsNull(userId)).willReturn(Optional.of(user));
        given(articleViewRepository.save(any(ArticleView.class)))
            .willAnswer(inv -> withId(inv.getArgument(0), UUID.randomUUID()));

        ArticleViewDto result = articleService.registerView(articleId, userId);

        assertThat(result.viewedBy()).isEqualTo(userId);
        assertThat(result.articleViewCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("이미 본 기사면 조회 수가 늘지 않는다")
    void registerViewAgain() {
        ArticleView existing = withId(new ArticleView(article, user), UUID.randomUUID());
        given(articleRepository.findByIdAndDeletedAtIsNull(articleId)).willReturn(Optional.of(article));
        given(articleViewRepository.findByArticleIdAndUserId(articleId, userId)).willReturn(Optional.of(existing));

        ArticleViewDto result = articleService.registerView(articleId, userId);

        assertThat(result.id()).isEqualTo(existing.getId());
        assertThat(article.getViewCount()).isZero();
        then(articleViewRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("사용자가 없으면 USER_NOT_FOUND")
    void registerViewUserNotFound() {
        given(articleRepository.findByIdAndDeletedAtIsNull(articleId)).willReturn(Optional.of(article));
        given(articleViewRepository.findByArticleIdAndUserId(articleId, userId)).willReturn(Optional.empty());
        given(userRepository.findByIdAndDeletedAtIsNull(userId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.registerView(articleId, userId))
            .extracting("errorCode").isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    @DisplayName("출처 목록은 4개")
    void sources() {
        assertThat(articleService.getSources()).containsExactly(
            ArticleSource.NAVER, ArticleSource.HANKYUNG, ArticleSource.CHOSUN, ArticleSource.YEONHAP);
    }

    @Test
    @DisplayName("논리 삭제하면 deletedAt이 기록된다")
    void softDelete() {
        given(articleRepository.findByIdAndDeletedAtIsNull(articleId)).willReturn(Optional.of(article));

        articleService.softDelete(articleId);

        assertThat(article.isDeleted()).isTrue();
    }

    @Test
    @DisplayName("물리 삭제하면 repository.delete가 호출되고, 없으면 ARTICLE_NOT_FOUND")
    void hardDelete() {
        given(articleRepository.findById(articleId)).willReturn(Optional.of(article));
        articleService.hardDelete(articleId);
        then(articleRepository).should().delete(article);

        UUID unknown = UUID.randomUUID();
        given(articleRepository.findById(unknown)).willReturn(Optional.empty());
        assertThatThrownBy(() -> articleService.hardDelete(unknown))
            .extracting("errorCode").isEqualTo(ErrorCode.ARTICLE_NOT_FOUND);
    }
}
