package com.sprint.monew.domain.article.collector;

import org.springframework.web.util.HtmlUtils;

/**
 * 외부 기사 텍스트 정리. Naver는 제목에 &lt;b&gt;태그와 &amp;quot; 같은 HTML 엔티티가 섞여서 온다.
 */
public final class TextUtils {

    private TextUtils() {
    }

    public static String clean(String raw) {
        if (raw == null) {
            return "";
        }
        String noTags = raw.replaceAll("<[^>]*>", "");
        return HtmlUtils.htmlUnescape(noTags).replaceAll("\\s+", " ").trim();
    }

    public static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
