package com.sprint.monew.domain.article.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.monew.domain.article.dto.ArticleDto;
import com.sprint.monew.domain.article.dto.ArticleSearchCondition;
import com.sprint.monew.domain.article.dto.ArticleViewDto;
import com.sprint.monew.domain.article.entity.ArticleSource;
import com.sprint.monew.domain.article.service.ArticleService;
import com.sprint.monew.global.dto.CursorPageResponse;
import com.sprint.monew.global.exception.ErrorCode;
import com.sprint.monew.global.exception.MonewException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ArticleController.class)
class ArticleControllerTest {

    private static final String HEADER = "Monew-Request-User-ID";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private ArticleService articleService;

    private final UUID userId = UUID.randomUUID();
    private final UUID articleId = UUID.randomUUID();
    private final ArticleDto dto = new ArticleDto(articleId, ArticleSource.HANKYUNG, "https://a.com", "제목",
        Instant.parse("2026-12-05T00:00:00Z"), "요약", 0, 3, true);

    @Test
    @DisplayName("목록 조회: 출처 여러 개와 시간대 없는 날짜를 받아서 조건으로 넘긴다")
    void search() throws Exception {
        given(articleService.search(any(), eq(userId)))
            .willReturn(new CursorPageResponse<>(List.of(dto), null, null, 1, 1, false));

        mockMvc.perform(get("/api/articles")
                .param("sourceIn", "NAVER", "HANKYUNG")
                .param("publishDateFrom", "2026-12-01T00:00:00")
                .param("orderBy", "publishDate")
                .param("direction", "DESC")
                .param("limit", "10")
                .header(HEADER, userId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].title").value("제목"))
            .andExpect(jsonPath("$.content[0].viewedByMe").value(true));

        ArgumentCaptor<ArticleSearchCondition> captor = ArgumentCaptor.forClass(ArticleSearchCondition.class);
        then(articleService).should().search(captor.capture(), eq(userId));
        assertThat(captor.getValue().sources()).containsExactly(ArticleSource.NAVER, ArticleSource.HANKYUNG);
        // 한국 시간 12/01 00:00 = UTC 11/30 15:00
        assertThat(captor.getValue().publishDateFrom()).isEqualTo(Instant.parse("2026-11-30T15:00:00Z"));
    }

    @Test
    @DisplayName("날짜 형식이 틀리면 400")
    void searchInvalidDate() throws Exception {
        mockMvc.perform(get("/api/articles")
                .param("publishDateFrom", "어제")
                .param("orderBy", "publishDate")
                .param("direction", "DESC")
                .param("limit", "10")
                .header(HEADER, userId))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("정렬 기준이 틀리면 400")
    void searchInvalidOrderBy() throws Exception {
        mockMvc.perform(get("/api/articles")
                .param("orderBy", "title")
                .param("direction", "DESC")
                .param("limit", "10")
                .header(HEADER, userId))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("단건 조회 성공 / 없으면 404")
    void getArticle() throws Exception {
        given(articleService.getArticle(articleId, userId)).willReturn(dto);
        mockMvc.perform(get("/api/articles/{id}", articleId).header(HEADER, userId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(articleId.toString()));

        UUID unknown = UUID.randomUUID();
        given(articleService.getArticle(unknown, userId))
            .willThrow(new MonewException(ErrorCode.ARTICLE_NOT_FOUND));
        mockMvc.perform(get("/api/articles/{id}", unknown).header(HEADER, userId))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("기사 뷰 등록")
    void view() throws Exception {
        given(articleService.registerView(articleId, userId)).willReturn(new ArticleViewDto(
            UUID.randomUUID(), userId, Instant.now(), articleId, ArticleSource.HANKYUNG, "https://a.com",
            "제목", Instant.now(), "요약", 0, 1));

        mockMvc.perform(post("/api/articles/{id}/article-views", articleId).header(HEADER, userId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.viewedBy").value(userId.toString()))
            .andExpect(jsonPath("$.articleViewCount").value(1));
    }

    @Test
    @DisplayName("출처 목록")
    void sources() throws Exception {
        given(articleService.getSources()).willReturn(List.of(ArticleSource.values()));

        mockMvc.perform(get("/api/articles/sources"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0]").value("NAVER"))
            .andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    @DisplayName("논리 삭제, 물리 삭제 → 204")
    void deletes() throws Exception {
        mockMvc.perform(delete("/api/articles/{id}", articleId)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/articles/{id}/hard", articleId)).andExpect(status().isNoContent());
    }
}
