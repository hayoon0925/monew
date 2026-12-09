package com.sprint.monew.domain.article.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.monew.domain.article.collector.CollectedArticle;
import com.sprint.monew.domain.article.collector.TextUtils;
import com.sprint.monew.domain.article.entity.ArticleSource;
import com.sprint.monew.domain.interest.entity.Interest;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class KeywordMatcherTest {

    private final Interest ai = new Interest("인공지능", List.of("AI", "머신러닝"));

    private CollectedArticle article(String title, String summary, String keyword) {
        return new CollectedArticle(ArticleSource.NAVER, "u", title, Instant.now(), summary, keyword);
    }

    @Test
    @DisplayName("관심사 키워드로 검색된 기사면 제목에 없어도 관련 있다")
    void bySearchKeyword() {
        assertThat(KeywordMatcher.matches(ai, article("반도체 수출", "내용", "ai"))).isTrue();
    }

    @Test
    @DisplayName("제목이나 요약에 키워드가 있으면 관련 있다 (대소문자 무시)")
    void byText() {
        assertThat(KeywordMatcher.matches(ai, article("Ai 시대", null, null))).isTrue();
        assertThat(KeywordMatcher.matches(ai, article("신기술", "머신러닝 활용", "다른키워드"))).isTrue();
    }

    @Test
    @DisplayName("어디에도 키워드가 없으면 관련 없다")
    void noMatch() {
        assertThat(KeywordMatcher.matches(ai, article("야구 개막", "프로야구", "야구"))).isFalse();
    }

    @Test
    @DisplayName("TextUtils: HTML 태그·엔티티 제거와 길이 자르기")
    void textUtils() {
        assertThat(TextUtils.clean("<b>AI</b> &amp; 로봇  ")).isEqualTo("AI & 로봇");
        assertThat(TextUtils.clean(null)).isEmpty();
        assertThat(TextUtils.truncate("abcdef", 3)).isEqualTo("abc");
        assertThat(TextUtils.truncate("ab", 3)).isEqualTo("ab");
    }
}
