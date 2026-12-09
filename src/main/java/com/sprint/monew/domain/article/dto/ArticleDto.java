package com.sprint.monew.domain.article.dto;

import com.sprint.monew.domain.article.entity.Article;
import com.sprint.monew.domain.article.entity.ArticleSource;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

public record ArticleDto(
    @Schema(description = "기사 ID") UUID id,
    @Schema(description = "출처") ArticleSource source,
    @Schema(description = "원본 기사 URL") String sourceUrl,
    @Schema(description = "제목") String title,
    @Schema(description = "날짜") Instant publishDate,
    @Schema(description = "요약") String summary,
    @Schema(description = "댓글 수") long commentCount,
    @Schema(description = "조회 수") long viewCount,
    @Schema(description = "요청자의 조회 여부") boolean viewedByMe
) {

    public static ArticleDto of(Article a, boolean viewedByMe) {
        return new ArticleDto(a.getId(), a.getSource(), a.getSourceUrl(), a.getTitle(),
            a.getPublishDate(), a.getSummary(), a.getCommentCount(), a.getViewCount(), viewedByMe);
    }
}
