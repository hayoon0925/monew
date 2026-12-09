package com.sprint.monew.domain.article.controller;

import com.sprint.monew.domain.article.dto.ArticleDto;
import com.sprint.monew.domain.article.dto.ArticleOrderBy;
import com.sprint.monew.domain.article.dto.ArticleSearchCondition;
import com.sprint.monew.domain.article.dto.ArticleViewDto;
import com.sprint.monew.domain.article.entity.ArticleSource;
import com.sprint.monew.domain.article.service.ArticleService;
import com.sprint.monew.global.constant.HeaderConstants;
import com.sprint.monew.global.dto.CursorPageResponse;
import com.sprint.monew.global.util.DateTimeParser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "뉴스 기사 관리", description = "뉴스 기사 관련 API")
@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;

    @Operation(summary = "뉴스 기사 목록 조회", description = "조건에 맞는 뉴스 기사 목록을 조회합니다.")
    @GetMapping
    public ResponseEntity<CursorPageResponse<ArticleDto>> search(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) UUID interestId,
        @RequestParam(required = false) List<ArticleSource> sourceIn,
        @RequestParam(required = false) String publishDateFrom,
        @RequestParam(required = false) String publishDateTo,
        @RequestParam ArticleOrderBy orderBy,
        @RequestParam Sort.Direction direction,
        @RequestParam(required = false) String cursor,
        @RequestParam(required = false) Instant after,
        @RequestParam @Min(1) @Max(100) int limit,
        @RequestHeader(HeaderConstants.REQUEST_USER_ID) UUID requestUserId
    ) {
        ArticleSearchCondition condition = new ArticleSearchCondition(
            keyword, interestId, sourceIn,
            DateTimeParser.parseFlexible(publishDateFrom, "publishDateFrom"),
            DateTimeParser.parseFlexible(publishDateTo, "publishDateTo"),
            orderBy, direction, cursor, after, limit);
        return ResponseEntity.ok(articleService.search(condition, requestUserId));
    }

    @Operation(summary = "뉴스 기사 단건 조회", description = "뉴스 기사 ID로 뉴스 기사 단건을 조회합니다.")
    @GetMapping("/{articleId}")
    public ResponseEntity<ArticleDto> getArticle(
        @PathVariable UUID articleId,
        @RequestHeader(HeaderConstants.REQUEST_USER_ID) UUID requestUserId
    ) {
        return ResponseEntity.ok(articleService.getArticle(articleId, requestUserId));
    }

    @Operation(summary = "기사 뷰 등록", description = "기사 뷰를 등록합니다.")
    @PostMapping("/{articleId}/article-views")
    public ResponseEntity<ArticleViewDto> view(
        @PathVariable UUID articleId,
        @RequestHeader(HeaderConstants.REQUEST_USER_ID) UUID requestUserId
    ) {
        return ResponseEntity.ok(articleService.registerView(articleId, requestUserId));
    }

    @Operation(summary = "출처 목록 조회", description = "출처 목록을 조회합니다.")
    @GetMapping("/sources")
    public ResponseEntity<List<ArticleSource>> getSources() {
        return ResponseEntity.ok(articleService.getSources());
    }

    @Operation(summary = "뉴스 기사 논리 삭제", description = "뉴스 기사를 논리적으로 삭제합니다.")
    @DeleteMapping("/{articleId}")
    public ResponseEntity<Void> delete(@PathVariable UUID articleId) {
        articleService.softDelete(articleId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "뉴스 기사 물리 삭제", description = "뉴스 기사를 물리적으로 삭제합니다.")
    @DeleteMapping("/{articleId}/hard")
    public ResponseEntity<Void> hardDelete(@PathVariable UUID articleId) {
        articleService.hardDelete(articleId);
        return ResponseEntity.noContent().build();
    }
}
