package com.sprint.monew.domain.article.dto;

import com.sprint.monew.domain.article.entity.ArticleSource;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;

public record ArticleSearchCondition(
    String keyword,
    UUID interestId,
    List<ArticleSource> sources,
    Instant publishDateFrom,
    Instant publishDateTo,
    ArticleOrderBy orderBy,
    Sort.Direction direction,
    String cursor,
    Instant after,
    int limit
) {
}
