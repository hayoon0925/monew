package com.sprint.monew.domain.article.collector;

import com.sprint.monew.domain.article.entity.ArticleSource;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.client.RestClient;

/**
 * Naver 검색 API(뉴스)로 키워드마다 최신 기사를 가져온다.
 * 문서: https://developers.naver.com/docs/serviceapi/search/news/news.md
 */
@Slf4j
public class NaverNewsCollector implements ArticleCollector {

    private static final String BASE_URL = "https://openapi.naver.com";

    private final RestClient restClient;
    private final String clientId;
    private final String clientSecret;
    private final int display;

    public NaverNewsCollector(RestClient.Builder builder, String clientId, String clientSecret, int display) {
        this.restClient = builder.baseUrl(BASE_URL).build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.display = display;
    }

    @Override
    public ArticleSource source() {
        return ArticleSource.NAVER;
    }

    @Override
    public List<CollectedArticle> collect(Collection<String> keywords) {
        if (clientId == null || clientId.isBlank()) {
            log.warn("[Naver] client-id가 설정되지 않아 수집을 건너뜁니다.");
            return List.of();
        }
        List<CollectedArticle> result = new ArrayList<>();
        for (String keyword : keywords) {
            NaverNewsResponse response = restClient.get()
                .uri("/v1/search/news.json?query={query}&display={display}&sort=date", keyword, display)
                .header("X-Naver-Client-Id", clientId)
                .header("X-Naver-Client-Secret", clientSecret)
                .retrieve()
                .body(NaverNewsResponse.class);

            if (response == null || response.items() == null) {
                continue;
            }
            for (NaverNewsResponse.Item item : response.items()) {
                result.add(new CollectedArticle(
                    ArticleSource.NAVER,
                    pickUrl(item),
                    TextUtils.clean(item.title()),
                    parseDate(item.pubDate()),
                    TextUtils.clean(item.description()),
                    keyword
                ));
            }
        }
        log.info("[Naver] 키워드 {}개로 기사 {}건 수집", keywords.size(), result.size());
        return result;
    }

    /** 언론사 원문 링크(originallink)가 있으면 그걸, 없으면 네이버 뉴스 링크 사용 */
    private String pickUrl(NaverNewsResponse.Item item) {
        return item.originallink() != null && !item.originallink().isBlank()
            ? item.originallink() : item.link();
    }

    /** 예: "Mon, 07 Dec 2026 10:00:00 +0900" */
    private Instant parseDate(String pubDate) {
        try {
            return ZonedDateTime.parse(pubDate, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
        } catch (DateTimeParseException | NullPointerException e) {
            return Instant.now();
        }
    }

    record NaverNewsResponse(List<Item> items) {

        record Item(String title, String originallink, String link, String description, String pubDate) {
        }
    }
}
