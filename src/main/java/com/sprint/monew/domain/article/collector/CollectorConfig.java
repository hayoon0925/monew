package com.sprint.monew.domain.article.collector;

import com.sprint.monew.domain.article.entity.ArticleSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * 수집기 4개를 Bean으로 등록. ArticleCollectService는 List<ArticleCollector>로 전부 주입받는다.
 * 피드 주소와 키는 application.yml(monew.collector.*)에서 바꿀 수 있다.
 */
@Configuration
public class CollectorConfig {

    @Bean
    public ArticleCollector naverNewsCollector(
        RestClient.Builder builder,
        @Value("${monew.naver.client-id:}") String clientId,
        @Value("${monew.naver.client-secret:}") String clientSecret,
        @Value("${monew.collector.naver.display:50}") int display
    ) {
        return new NaverNewsCollector(builder, clientId, clientSecret, display);
    }

    @Bean
    public ArticleCollector hankyungCollector(RestClient.Builder builder,
        @Value("${monew.collector.rss.hankyung}") String url) {
        return new RssArticleCollector(ArticleSource.HANKYUNG, url, builder);
    }

    @Bean
    public ArticleCollector chosunCollector(RestClient.Builder builder,
        @Value("${monew.collector.rss.chosun}") String url) {
        return new RssArticleCollector(ArticleSource.CHOSUN, url, builder);
    }

    @Bean
    public ArticleCollector yonhapCollector(RestClient.Builder builder,
        @Value("${monew.collector.rss.yonhap}") String url) {
        return new RssArticleCollector(ArticleSource.YEONHAP, url, builder);
    }
}
