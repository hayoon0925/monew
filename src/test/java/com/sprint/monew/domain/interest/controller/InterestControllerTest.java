package com.sprint.monew.domain.interest.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sprint.monew.domain.interest.dto.InterestDto;
import com.sprint.monew.domain.interest.dto.InterestRegisterRequest;
import com.sprint.monew.domain.interest.dto.InterestUpdateRequest;
import com.sprint.monew.domain.interest.dto.SubscriptionDto;
import com.sprint.monew.domain.interest.service.InterestService;
import com.sprint.monew.global.dto.CursorPageResponse;
import com.sprint.monew.global.exception.ErrorCode;
import com.sprint.monew.global.exception.MonewException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(InterestController.class)
class InterestControllerTest {

    private static final String HEADER = "Monew-Request-User-ID";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private InterestService interestService;

    private final UUID userId = UUID.randomUUID();
    private final UUID interestId = UUID.randomUUID();
    private final InterestDto dto = new InterestDto(interestId, "경제", List.of("주식"), 3, false);

    @Test
    @DisplayName("목록 조회 성공")
    void search() throws Exception {
        given(interestService.search(any(), eq(userId)))
            .willReturn(new CursorPageResponse<>(List.of(dto), "3", Instant.now(), 1, 5, true));

        mockMvc.perform(get("/api/interests")
                .param("orderBy", "subscriberCount")
                .param("direction", "DESC")
                .param("limit", "1")
                .header(HEADER, userId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].name").value("경제"))
            .andExpect(jsonPath("$.nextCursor").value("3"))
            .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    @DisplayName("정렬 기준이 잘못되면 400")
    void searchInvalidOrderBy() throws Exception {
        mockMvc.perform(get("/api/interests")
                .param("orderBy", "createdAt")
                .param("direction", "DESC")
                .param("limit", "10")
                .header(HEADER, userId))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("limit이 0이면 400")
    void searchInvalidLimit() throws Exception {
        mockMvc.perform(get("/api/interests")
                .param("orderBy", "name")
                .param("direction", "ASC")
                .param("limit", "0")
                .header(HEADER, userId))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("요청자 헤더가 없으면 400")
    void searchNoHeader() throws Exception {
        mockMvc.perform(get("/api/interests")
                .param("orderBy", "name")
                .param("direction", "ASC")
                .param("limit", "10"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("등록 성공 시 201")
    void register() throws Exception {
        given(interestService.register(any())).willReturn(dto);

        mockMvc.perform(post("/api/interests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new InterestRegisterRequest("경제", List.of("주식")))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(interestId.toString()));
    }

    @Test
    @DisplayName("키워드가 비어 있으면 400")
    void registerEmptyKeywords() throws Exception {
        mockMvc.perform(post("/api/interests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new InterestRegisterRequest("경제", List.of()))))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("유사 관심사가 있으면 409")
    void registerSimilar() throws Exception {
        given(interestService.register(any()))
            .willThrow(new MonewException(ErrorCode.SIMILAR_INTEREST_EXISTS));

        mockMvc.perform(post("/api/interests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new InterestRegisterRequest("경제", List.of("주식")))))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("키워드 수정 성공")
    void update() throws Exception {
        given(interestService.updateKeywords(eq(interestId), any(), any())).willReturn(dto);

        mockMvc.perform(patch("/api/interests/{id}", interestId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new InterestUpdateRequest(List.of("주식")))))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("삭제 성공 시 204")
    void deleteInterest() throws Exception {
        mockMvc.perform(delete("/api/interests/{id}", interestId))
            .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("구독 성공")
    void subscribe() throws Exception {
        given(interestService.subscribe(interestId, userId)).willReturn(
            new SubscriptionDto(UUID.randomUUID(), interestId, "경제", List.of("주식"), 4, Instant.now()));

        mockMvc.perform(post("/api/interests/{id}/subscriptions", interestId).header(HEADER, userId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.interestSubscriberCount").value(4));
    }

    @Test
    @DisplayName("없는 관심사 구독 시 404")
    void subscribeNotFound() throws Exception {
        given(interestService.subscribe(interestId, userId))
            .willThrow(new MonewException(ErrorCode.INTEREST_NOT_FOUND));

        mockMvc.perform(post("/api/interests/{id}/subscriptions", interestId).header(HEADER, userId))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("구독 취소 성공")
    void unsubscribe() throws Exception {
        mockMvc.perform(delete("/api/interests/{id}/subscriptions", interestId).header(HEADER, userId))
            .andExpect(status().isOk());
    }
}
