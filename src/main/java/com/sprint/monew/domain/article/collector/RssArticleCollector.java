package com.sprint.monew.domain.article.collector;

import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import com.sprint.monew.domain.article.entity.ArticleSource;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.client.RestClient;

/**
 * RSS 피드 수집기. 한국경제, 조선일보, 연합뉴스가 같은 클래스를 피드 주소만 바꿔서 사용한다.
 * RSS는 검색 기능이 없으므로 최신 기사 전체를 받은 뒤, 제목/요약에 키워드가 있는 기사만 고른다.
 */
@Slf4j
public class RssArticleCollector implements ArticleCollector {

    private final ArticleSource source;
    private final String feedUrl;
    private final RestClient restClient;

    public RssArticleCollector(ArticleSource source, String feedUrl, RestClient.Builder builder) {
        this.source = source;
        this.feedUrl = feedUrl;
        this.restClient = builder.build();
    }

    @Override
    public ArticleSource source() {
        return source;
    }

    @Override
    public List<CollectedArticle> collect(Collection<String> keywords) {
        byte[] xml = restClient.get().uri(feedUrl).retrieve().body(byte[].class);
        List<CollectedArticle> result = parse(xml, keywords);
        log.info("[{}] RSS에서 키워드 관련 기사 {}건 수집", source, result.size());
        return result;
    }

    /** 테스트에서 네트워크 없이 검증할 수 있도록 파싱 로직을 분리 */
    List<CollectedArticle> parse(byte[] xml, Collection<String> keywords) {
        if (xml == null || xml.length == 0) {
            return List.of();
        }
        try {
            SyndFeed feed = new SyndFeedInput().build(new XmlReader(new ByteArrayInputStream(xml)));
            List<CollectedArticle> result = new ArrayList<>();
            for (SyndEntry entry : feed.getEntries()) {
                String title = TextUtils.clean(entry.getTitle());
                String summary = entry.getDescription() == null ? "" : TextUtils.clean(entry.getDescription().getValue());

                findKeyword(title + " " + summary, keywords).ifPresent(keyword ->
                    result.add(new CollectedArticle(
                        source,
                        entry.getLink(),
                        title,
                        toInstant(entry.getPublishedDate() != null ? entry.getPublishedDate() : entry.getUpdatedDate()),
                        summary,
                        keyword
                    )));
            }
            return result;
        } catch (Exception e) {
            throw new IllegalStateException("RSS 파싱 실패: " + feedUrl, e);
        }
    }

    private Optional<String> findKeyword(String text, Collection<String> keywords) {
        String lower = text.toLowerCase();
        return keywords.stream().filter(k -> lower.contains(k.toLowerCase())).findFirst();
    }

    private Instant toInstant(Date date) {
        return date == null ? Instant.now() : date.toInstant();
    }
}
