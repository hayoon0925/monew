package com.sprint.monew.domain.interest.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SimilarityCheckerTest {

    @ParameterizedTest(name = "\"{0}\" vs \"{1}\" → 유사: {2}")
    @DisplayName("이름이 80% 이상 비슷하면 유사하다고 판단한다")
    @CsvSource({
        "인공지능, 인공지능, true",
        "인공지능, 인공 지능, true",       // 공백 무시
        "Economy, economy, true",          // 대소문자 무시
        "프로그래밍, 프로그래밍언어, false", // 5/7 ≈ 0.71
        "스포츠, 스포츠뉴스, false",         // 3/5 = 0.6
        "축구, 야구, false",                // 1/2 = 0.5
        "주식투자, 주식 투자하기, false"      // 4/6 ≈ 0.67
    })
    void isSimilar(String a, String b, boolean expected) {
        assertThat(SimilarityChecker.isSimilar(a, b)).isEqualTo(expected);
    }

    @org.junit.jupiter.api.Test
    @DisplayName("빈 문자열끼리는 같은 것으로 본다")
    void empty() {
        assertThat(SimilarityChecker.similarity("", " ")).isEqualTo(1.0);
    }
}
