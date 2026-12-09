package com.sprint.monew.domain.article.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import com.sprint.monew.domain.article.collector.ArticleCollector;
import com.sprint.monew.domain.article.collector.CollectedArticle;
import com.sprint.monew.domain.article.entity.Article;
import com.sprint.monew.domain.article.entity.ArticleSource;
import com.sprint.monew.domain.article.repository.ArticleRepository;
import com.sprint.monew.domain.article.service.ArticleCollectService.CollectResult;
import com.sprint.monew.domain.interest.entity.Interest;
import com.sprint.monew.domain.interest.repository.InterestRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ArticleCollectServiceTest {

    private ArticleCollector naver;
    private ArticleCollector rss;
    private InterestRepository interestRepository;
    private ArticleRepository articleRepository;
    private ArticleCollectService service;

    private final Interest economy = new Interest("경제", List.of("금리", "주식"));
    private final Interest sports = new Interest("스포츠", List.of("야구"));

    @BeforeEach
    void setUp() {
        naver = mock(ArticleCollector.class);
        rss = mock(ArticleCollector.class);
        interestRepository = mock(InterestRepository.class);
        articleRepository = mock(ArticleRepository.class);
        service = new ArticleCollectService(List.of(naver, rss), interestRepository, articleRepository);

        given(interestRepository.findAll()).willReturn(List.of(economy, sports));
        given(articleRepository.saveAll(any())).willAnswer(inv -> inv.getArgument(0));
    }

    private CollectedArticle article(ArticleSource source, String url, String title, String keyword) {
        return new CollectedArticle(source, url, title, Instant.now(), "요약", keyword);
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("중복 URL과 이미 저장된 기사는 빼고, 관련 관심사와 함께 저장한다")
    void collectAll() {
        given(naver.collect(anyCollection())).willReturn(List.of(
            article(ArticleSource.NAVER, "u1", "금리 동결", "금리"),
            article(ArticleSource.NAVER, "u2", "이미 저장된 기사", "주식")
        ));
        given(rss.collect(anyCollection())).willReturn(List.of(
            article(ArticleSource.HANKYUNG, "u1", "금리 동결(중복)", "금리"),   // 수집기끼리 중복
            article(ArticleSource.HANKYUNG, "u3", "야구와 금리", "야구")         // 관심사 2개 모두 관련
        ));
        given(articleRepository.findExistingSourceUrls(anyCollection())).willReturn(Set.of("u2"));

        CollectResult result = service.collectAll();

        assertThat(result.fetchedCount()).isEqualTo(4);
        assertThat(result.savedCount()).isEqualTo(2);

        ArgumentCaptor<List<Article>> captor = ArgumentCaptor.forClass(List.class);
        then(articleRepository).should().saveAll(captor.capture());
        List<Article> saved = captor.getValue();
        assertThat(saved).extracting(Article::getSourceUrl).containsExactly("u1", "u3");
        assertThat(saved.get(0).getInterests()).containsExactly(economy);
        assertThat(saved.get(1).getInterests()).containsExactlyInAnyOrder(economy, sports);
    }

    @Test
    @DisplayName("한 수집기가 실패해도 다른 수집기 결과는 저장한다")
    void oneCollectorFails() {
        given(naver.collect(anyCollection())).willThrow(new RuntimeException("Naver 장애"));
        given(naver.source()).willReturn(ArticleSource.NAVER);
        given(rss.collect(anyCollection())).willReturn(List.of(
            article(ArticleSource.CHOSUN, "u9", "주식 시장 마감", null)));
        given(articleRepository.findExistingSourceUrls(anyCollection())).willReturn(Set.of());

        CollectResult result = service.collectAll();

        assertThat(result.savedCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("관련 관심사가 하나도 없는 기사는 저장하지 않는다")
    void noMatchingInterest() {
        given(naver.collect(anyCollection())).willReturn(List.of(
            article(ArticleSource.NAVER, "u5", "날씨 소식", "날씨")));
        given(rss.collect(anyCollection())).willReturn(List.of());
        given(articleRepository.findExistingSourceUrls(anyCollection())).willReturn(Set.of());

        assertThat(service.collectAll().savedCount()).isZero();
    }

    @Test
    @DisplayName("관심사가 없으면 수집기를 호출하지 않는다")
    void noInterests() {
        given(interestRepository.findAll()).willReturn(List.of());

        CollectResult result = service.collectAll();

        assertThat(result.savedCount()).isZero();
        then(naver).should(never()).collect(any());
    }
}
