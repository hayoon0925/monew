package com.sprint.monew.domain.article.service;

import com.sprint.monew.domain.article.collector.CollectedArticle;
import com.sprint.monew.domain.interest.entity.Interest;

/**
 * 수집한 기사가 어떤 관심사와 관련 있는지 판단한다.
 * - 관심사의 키워드로 검색해서 나온 기사면 관련 있음 (Naver는 본문에만 키워드가 있어도 검색되므로)
 * - 또는 제목/요약에 관심사 키워드가 하나라도 들어 있으면 관련 있음 (대소문자 무시)
 */
public final class KeywordMatcher {

    private KeywordMatcher() {
    }

    public static boolean matches(Interest interest, CollectedArticle article) {
        String searchKeyword = article.searchKeyword();
        if (searchKeyword != null
            && interest.getKeywords().stream().anyMatch(k -> k.equalsIgnoreCase(searchKeyword))) {
            return true;
        }
        String text = (nullToEmpty(article.title()) + " " + nullToEmpty(article.summary())).toLowerCase();
        return interest.getKeywords().stream().anyMatch(k -> text.contains(k.toLowerCase()));
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
