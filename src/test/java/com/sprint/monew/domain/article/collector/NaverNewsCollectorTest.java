package com.sprint.monew.domain.article.collector;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.sprint.monew.domain.article.entity.ArticleSource;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * 실제 Naver 서버 대신 MockRestServiceServer가 가짜 응답을 돌려준다 → 네트워크·API 키 없이 테스트 가능.
 */
class NaverNewsCollectorTest {

    private static final String RESPONSE = """
        {
          "items": [
            {
              "title": "<b>AI</b> 반도체 &quot;수출&quot; 급증",
              "originallink": "https://news.example.com/1",
              "link": "https://n.news.naver.com/1",
              "description": "올해 <b>AI</b> 반도체 수출이...",
              "pubDate": "Mon, 07 Dec 2026 10:00:00 +0900"
            },
            {
              "title": "원문 링크 없는 기사",
              "originallink": "",
              "link": "https://n.news.naver.com/2",
              "description": "내용",
              "pubDate": "잘못된 날짜"
            }
          ]
        }
        """;

    @Test
    @DisplayName("Naver 응답을 CollectedArticle로 변환한다 (HTML 태그 제거, 링크 선택, 날짜 변환)")
    void collect() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(org.hamcrest.Matchers.startsWith(
                "https://openapi.naver.com/v1/search/news.json")))
            .andExpect(header("X-Naver-Client-Id", "id"))
            .andRespond(withSuccess(RESPONSE, MediaType.APPLICATION_JSON));

        NaverNewsCollector collector = new NaverNewsCollector(builder, "id", "secret", 10);
        List<CollectedArticle> result = collector.collect(List.of("AI"));

        assertThat(result).hasSize(2);
        CollectedArticle first = result.get(0);
        assertThat(first.source()).isEqualTo(ArticleSource.NAVER);
        assertThat(first.title()).isEqualTo("AI 반도체 \"수출\" 급증");
        assertThat(first.sourceUrl()).isEqualTo("https://news.example.com/1");
        assertThat(first.publishDate()).isEqualTo(Instant.parse("2026-12-07T01:00:00Z"));
        assertThat(first.searchKeyword()).isEqualTo("AI");

        CollectedArticle second = result.get(1);
        assertThat(second.sourceUrl()).isEqualTo("https://n.news.naver.com/2");
        assertThat(second.publishDate()).isNotNull();   // 날짜가 깨져도 현재 시각으로 대체
        server.verify();
    }

    @Test
    @DisplayName("client-id가 없으면 요청하지 않고 빈 목록을 반환한다")
    void noClientId() {
        NaverNewsCollector collector = new NaverNewsCollector(RestClient.builder(), "", "", 10);

        assertThat(collector.collect(List.of("AI"))).isEmpty();
        assertThat(collector.source()).isEqualTo(ArticleSource.NAVER);
    }
}
