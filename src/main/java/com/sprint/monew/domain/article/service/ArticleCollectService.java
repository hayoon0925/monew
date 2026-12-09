package com.sprint.monew.domain.article.service;

import com.sprint.monew.domain.article.collector.ArticleCollector;
import com.sprint.monew.domain.article.collector.CollectedArticle;
import com.sprint.monew.domain.article.collector.TextUtils;
import com.sprint.monew.domain.article.entity.Article;
import com.sprint.monew.domain.article.repository.ArticleRepository;
import com.sprint.monew.domain.interest.entity.Interest;
import com.sprint.monew.domain.interest.repository.InterestRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 기사 수집 흐름
 * 1. 모든 관심사의 키워드를 모은다
 * 2. 수집기 4개(Naver, 한국경제, 조선일보, 연합뉴스)를 차례로 실행 (하나가 실패해도 나머지는 계속)
 * 3. URL 기준으로 중복 제거 (수집기끼리 겹치는 것 + 이미 DB에 있는 것)
 * 4. 기사마다 관련 관심사를 찾아서 함께 저장
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleCollectService {

    private final List<ArticleCollector> collectors;
    private final InterestRepository interestRepository;
    private final ArticleRepository articleRepository;

    @Transactional
    public CollectResult collectAll() {
        List<Interest> interests = interestRepository.findAll();
        Set<String> keywords = new LinkedHashSet<>();
        interests.forEach(i -> keywords.addAll(i.getKeywords()));
        if (keywords.isEmpty()) {
            log.info("[수집] 등록된 관심사 키워드가 없어 수집을 건너뜁니다.");
            return new CollectResult(0, 0, List.of());
        }

        Map<String, CollectedArticle> byUrl = new LinkedHashMap<>();
        int fetched = 0;
        for (ArticleCollector collector : collectors) {
            try {
                List<CollectedArticle> articles = collector.collect(keywords);
                fetched += articles.size();
                articles.stream()
                    .filter(a -> a.sourceUrl() != null && !a.sourceUrl().isBlank())
                    .forEach(a -> byUrl.putIfAbsent(a.sourceUrl(), a));
            } catch (Exception e) {
                log.error("[수집] {} 수집 실패 - 다른 출처는 계속 진행합니다. 원인: {}",
                    collector.source(), e.getMessage(), e);
            }
        }

        if (!byUrl.isEmpty()) {
            Set<String> existing = articleRepository.findExistingSourceUrls(byUrl.keySet());
            existing.forEach(byUrl::remove);
        }

        List<Article> toSave = new ArrayList<>();
        for (CollectedArticle collected : byUrl.values()) {
            List<Interest> matched = interests.stream()
                .filter(i -> KeywordMatcher.matches(i, collected))
                .toList();
            if (matched.isEmpty()) {
                continue;
            }
            toSave.add(new Article(
                collected.source(),
                collected.sourceUrl(),
                TextUtils.truncate(collected.title(), 500),
                collected.publishDate(),
                TextUtils.truncate(collected.summary(), 10000),
                matched
            ));
        }
        List<Article> saved = articleRepository.saveAll(toSave);

        log.info("[수집] 가져온 기사 {}건 → 새로 저장 {}건", fetched, saved.size());
        return new CollectResult(fetched, saved.size(), saved);
    }

    /**
     * @param savedArticles 새로 저장된 기사 (7단계에서 관심사 구독자에게 알림을 보낼 때 사용)
     */
    public record CollectResult(int fetchedCount, int savedCount, List<Article> savedArticles) {
    }
}
