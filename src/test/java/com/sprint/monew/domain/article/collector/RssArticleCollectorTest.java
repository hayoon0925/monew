package com.sprint.monew.domain.article.collector;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.sprint.monew.domain.article.entity.ArticleSource;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RssArticleCollectorTest {

    private static final String FEED_URL = "https://rss.example.com/feed.xml";

    private static final String RSS = """
        <?xml version="1.0" encoding="UTF-8"?>
        <rss version="2.0">
          <channel>
            <title>테스트 피드</title>
            <link>https://rss.example.com</link>
            <description>desc</description>
            <item>
              <title>금리 인상 발표</title>
              <link>https://rss.example.com/a1</link>
              <description><![CDATA[<p>한국은행이 기준<b>금리</b>를...</p>]]></description>
              <pubDate>Mon, 07 Dec 2026 09:00:00 +0900</pubDate>
            </item>
            <item>
              <title>야구 개막전</title>
              <link>https://rss.example.com/a2</link>
              <description>프로야구가 개막했다</description>
            </item>
            <item>
              <title>날씨 소식</title>
              <link>https://rss.example.com/a3</link>
              <description>내일은 맑음</description>
            </item>
          </channel>
        </rss>
        """;

    @Test
    @DisplayName("피드에서 키워드가 들어 있는 기사만 고른다")
    void collect() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(FEED_URL))
            .andRespond(withSuccess(RSS.getBytes(StandardCharsets.UTF_8), MediaType.APPLICATION_XML));

        RssArticleCollector collector = new RssArticleCollector(ArticleSource.HANKYUNG, FEED_URL, builder);
        List<CollectedArticle> result = collector.collect(List.of("금리", "야구"));

        assertThat(result).extracting(CollectedArticle::sourceUrl)
            .containsExactly("https://rss.example.com/a1", "https://rss.example.com/a2");
        assertThat(result.get(0).summary()).isEqualTo("한국은행이 기준금리를...");
        assertThat(result.get(0).searchKeyword()).isEqualTo("금리");
        assertThat(result.get(1).publishDate()).isNotNull();   // pubDate 없으면 현재 시각
        assertThat(collector.source()).isEqualTo(ArticleSource.HANKYUNG);
        server.verify();
    }

    @Test
    @DisplayName("빈 응답이면 빈 목록")
    void empty() {
        RssArticleCollector collector =
            new RssArticleCollector(ArticleSource.CHOSUN, FEED_URL, RestClient.builder());

        assertThat(collector.parse(new byte[0], List.of("금리"))).isEmpty();
    }

    @Test
    @DisplayName("XML이 깨져 있으면 예외")
    void broken() {
        RssArticleCollector collector =
            new RssArticleCollector(ArticleSource.YEONHAP, FEED_URL, RestClient.builder());

        assertThatThrownBy(() -> collector.parse("<rss><broken".getBytes(), List.of("금리")))
            .isInstanceOf(IllegalStateException.class);
    }
}
