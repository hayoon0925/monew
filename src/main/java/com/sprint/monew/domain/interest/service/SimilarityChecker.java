package com.sprint.monew.domain.interest.service;

/**
 * 문자열 유사도 계산 (레벤슈타인 거리 기반).
 * 유사도 = 1 - (편집 거리 / 긴 문자열 길이)
 * 예: "인공지능" vs "인공 지능" → 공백 제거 후 같음 → 1.0
 *     "경제" vs "경제뉴스" → 거리 2 / 길이 4 → 0.5
 */
public final class SimilarityChecker {

    /** 이 값 이상이면 "유사한 관심사"로 본다 */
    public static final double THRESHOLD = 0.8;

    private SimilarityChecker() {
    }

    public static boolean isSimilar(String a, String b) {
        return similarity(a, b) >= THRESHOLD;
    }

    public static double similarity(String a, String b) {
        String s1 = normalize(a);
        String s2 = normalize(b);
        int maxLen = Math.max(s1.length(), s2.length());
        if (maxLen == 0) {
            return 1.0;
        }
        return 1.0 - (double) levenshtein(s1, s2) / maxLen;
    }

    /** 대소문자, 공백 차이는 무시 */
    private static String normalize(String s) {
        return s == null ? "" : s.replaceAll("\\s+", "").toLowerCase();
    }

    /** 한 문자열을 다른 문자열로 바꾸는 데 필요한 최소 편집(삽입·삭제·교체) 횟수 */
    private static int levenshtein(String s1, String s2) {
        int[] prev = new int[s2.length() + 1];
        int[] curr = new int[s2.length() + 1];
        for (int j = 0; j <= s2.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= s1.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= s2.length(); j++) {
                int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        return prev[s2.length()];
    }
}
