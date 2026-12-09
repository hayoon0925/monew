package com.sprint.monew.domain.article.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sprint.monew.domain.article.dto.ArticleOrderBy;
import com.sprint.monew.domain.article.dto.ArticleSearchCondition;
import com.sprint.monew.domain.article.entity.Article;
import com.sprint.monew.domain.article.entity.ArticleSource;
import com.sprint.monew.domain.article.entity.ArticleView;
import com.sprint.monew.domain.interest.entity.Interest;
import com.sprint.monew.domain.interest.repository.InterestRepository;
import com.sprint.monew.domain.user.entity.User;
import com.sprint.monew.domain.user.repository.UserRepository;
import com.sprint.monew.global.config.JpaConfig;
import com.sprint.monew.global.exception.MonewException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@Import(JpaConfig.class)
class ArticleRepositoryTest {

    @Autowired
    private ArticleRepository articleRepository;
    @Autowired
    private ArticleViewRepository articleViewRepository;
    @Autowired
    private InterestRepository interestRepository;
    @Autowired
    private UserRepository userRepository;

    private Interest economy;
    private Interest sports;
    private Article a1;   // 경제, 한경, 12/01, 조회 5
    private Article a2;   // 경제, 조선, 12/03, 조회 1
    private Article a3;   // 스포츠, 연합, 12/05, 조회 3
    private Article deleted;

    @BeforeEach
    void setUp() {
        economy = interestRepository.save(new Interest("경제", List.of("금리")));
        sports = interestRepository.save(new Interest("스포츠", List.of("야구")));

        a1 = save(ArticleSource.HANKYUNG, "u1", "금리 인상", "2026-12-01T00:00:00Z", 5, economy);
        a2 = save(ArticleSource.CHOSUN, "u2", "주식 시장", "2026-12-03T00:00:00Z", 1, economy);
        a3 = save(ArticleSource.YEONHAP, "u3", "야구 개막", "2026-12-05T00:00:00Z", 3, sports);
        deleted = save(ArticleSource.HANKYUNG, "u4", "삭제된 금리 기사", "2026-12-06T00:00:00Z", 9, economy);
        deleted.softDelete();
        articleRepository.flush();
    }

    private Article save(ArticleSource source, String url, String title, String date, int views,
        Interest interest) {
        Article article = new Article(source, url, title, Instant.parse(date), title + " 요약", List.of(interest));
        for (int i = 0; i < views; i++) {
            article.increaseViewCount();
        }
        return articleRepository.save(article);
    }

    private ArticleSearchCondition cond(String keyword, UUID interestId, List<ArticleSource> sources,
        Instant from, Instant to, ArticleOrderBy orderBy, Sort.Direction dir, String cursor, Instant after,
        int limit) {
        return new ArticleSearchCondition(keyword, interestId, sources, from, to, orderBy, dir, cursor, after, limit);
    }

    private ArticleSearchCondition byDateDesc(int limit) {
        return cond(null, null, null, null, null, ArticleOrderBy.publishDate, Sort.Direction.DESC, null, null, limit);
    }

    @Test
    @DisplayName("논리 삭제된 기사는 제외하고 발행일 내림차순으로 조회한다")
    void excludeDeleted() {
        List<Article> result = articleRepository.searchByCursor(byDateDesc(10));

        assertThat(result).extracting(Article::getSourceUrl).containsExactly("u3", "u2", "u1");
        assertThat(articleRepository.countByCondition(byDateDesc(10))).isEqualTo(3);
    }

    @Test
    @DisplayName("발행일 커서로 다음 페이지를 가져온다")
    void cursorByPublishDate() {
        List<Article> result = articleRepository.searchByCursor(cond(null, null, null, null, null,
            ArticleOrderBy.publishDate, Sort.Direction.DESC, a3.getPublishDate().toString(), a3.getCreatedAt(), 10));

        assertThat(result).extracting(Article::getSourceUrl).containsExactly("u2", "u1");
    }

    @Test
    @DisplayName("조회 수 오름차순 + 커서")
    void cursorByViewCount() {
        List<Article> result = articleRepository.searchByCursor(cond(null, null, null, null, null,
            ArticleOrderBy.viewCount, Sort.Direction.ASC, "1", a2.getCreatedAt(), 10));

        assertThat(result).extracting(Article::getSourceUrl).containsExactly("u3", "u1");
    }

    @Test
    @DisplayName("검색어, 관심사, 출처, 날짜 범위로 거른다")
    void filters() {
        assertThat(articleRepository.searchByCursor(cond("금리", null, null, null, null,
            ArticleOrderBy.publishDate, Sort.Direction.DESC, null, null, 10)))
            .extracting(Article::getSourceUrl).containsExactly("u1");

        assertThat(articleRepository.searchByCursor(cond(null, economy.getId(), null, null, null,
            ArticleOrderBy.publishDate, Sort.Direction.DESC, null, null, 10)))
            .extracting(Article::getSourceUrl).containsExactly("u2", "u1");

        assertThat(articleRepository.searchByCursor(cond(null, null,
            List.of(ArticleSource.YEONHAP, ArticleSource.CHOSUN), null, null,
            ArticleOrderBy.publishDate, Sort.Direction.DESC, null, null, 10)))
            .extracting(Article::getSourceUrl).containsExactly("u3", "u2");

        assertThat(articleRepository.searchByCursor(cond(null, null, null,
            Instant.parse("2026-12-02T00:00:00Z"), Instant.parse("2026-12-04T00:00:00Z"),
            ArticleOrderBy.publishDate, Sort.Direction.DESC, null, null, 10)))
            .extracting(Article::getSourceUrl).containsExactly("u2");
    }

    @Test
    @DisplayName("잘못된 커서는 예외")
    void invalidCursor() {
        assertThatThrownBy(() -> articleRepository.searchByCursor(cond(null, null, null, null, null,
            ArticleOrderBy.publishDate, Sort.Direction.DESC, "not-a-date", null, 10)))
            .isInstanceOf(MonewException.class);
    }

    @Test
    @DisplayName("내가 본 기사 ID만 한 번에 조회한다")
    void viewedIds() {
        User user = userRepository.save(new User("woody@monew.com", "우디", "pw"));
        articleViewRepository.save(new ArticleView(a1, user));

        assertThat(articleViewRepository.findViewedArticleIds(user.getId(), List.of(a1.getId(), a2.getId())))
            .containsExactly(a1.getId());
        assertThat(articleViewRepository.existsByArticleIdAndUserId(a1.getId(), user.getId())).isTrue();
        assertThat(articleRepository.findByIdAndDeletedAtIsNull(deleted.getId())).isEmpty();
    }
}
