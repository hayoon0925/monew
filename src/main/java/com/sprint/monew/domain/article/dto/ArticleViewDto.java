package com.sprint.monew.domain.article.dto;

import com.sprint.monew.domain.article.entity.Article;
import com.sprint.monew.domain.article.entity.ArticleSource;
import com.sprint.monew.domain.article.entity.ArticleView;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

public record ArticleViewDto(
    @Schema(description = "기사 조회 ID") UUID id,
    @Schema(description = "기사를 조회한 사용자 ID") UUID viewedBy,
    @Schema(description = "기사를 본 날짜") Instant createdAt,
    @Schema(description = "기사 ID") UUID articleId,
    @Schema(description = "출처") ArticleSource source,
    @Schema(description = "원본 기사 URL") String sourceUrl,
    @Schema(description = "제목") String articleTitle,
    @Schema(description = "날짜") Instant articlePublishedDate,
    @Schema(description = "요약") String articleSummary,
    @Schema(description = "댓글 수") long articleCommentCount,
    @Schema(description = "조회 수") long articleViewCount
) {

    public static ArticleViewDto from(ArticleView view) {
        Article a = view.getArticle();
        return new ArticleViewDto(view.getId(), view.getUser().getId(), view.getCreatedAt(),
            a.getId(), a.getSource(), a.getSourceUrl(), a.getTitle(), a.getPublishDate(),
            a.getSummary(), a.getCommentCount(), a.getViewCount());
    }
}
