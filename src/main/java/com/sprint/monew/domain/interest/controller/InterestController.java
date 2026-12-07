package com.sprint.monew.domain.interest.controller;

import com.sprint.monew.domain.interest.dto.InterestDto;
import com.sprint.monew.domain.interest.dto.InterestOrderBy;
import com.sprint.monew.domain.interest.dto.InterestRegisterRequest;
import com.sprint.monew.domain.interest.dto.InterestSearchCondition;
import com.sprint.monew.domain.interest.dto.InterestUpdateRequest;
import com.sprint.monew.domain.interest.dto.SubscriptionDto;
import com.sprint.monew.domain.interest.service.InterestService;
import com.sprint.monew.global.constant.HeaderConstants;
import com.sprint.monew.global.dto.CursorPageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "관심사 관리", description = "관심사 관련 API")
@RestController
@RequestMapping("/api/interests")
@RequiredArgsConstructor
public class InterestController {

    private final InterestService interestService;

    @Operation(summary = "관심사 목록 조회", description = "조건에 맞는 관심사 목록을 조회합니다.")
    @GetMapping
    public ResponseEntity<CursorPageResponse<InterestDto>> search(
        @RequestParam(required = false) String keyword,
        @RequestParam InterestOrderBy orderBy,
        @RequestParam Sort.Direction direction,
        @RequestParam(required = false) String cursor,
        @RequestParam(required = false) Instant after,
        @RequestParam @Min(1) @Max(100) int limit,
        @RequestHeader(HeaderConstants.REQUEST_USER_ID) UUID requestUserId
    ) {
        InterestSearchCondition condition =
            new InterestSearchCondition(keyword, orderBy, direction, cursor, after, limit);
        return ResponseEntity.ok(interestService.search(condition, requestUserId));
    }

    @Operation(summary = "관심사 등록", description = "새로운 관심사를 등록합니다.")
    @PostMapping
    public ResponseEntity<InterestDto> register(@Valid @RequestBody InterestRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(interestService.register(request));
    }

    @Operation(summary = "관심사 정보 수정", description = "관심사의 키워드를 수정합니다.")
    @PatchMapping("/{interestId}")
    public ResponseEntity<InterestDto> update(
        @PathVariable UUID interestId,
        @RequestHeader(value = HeaderConstants.REQUEST_USER_ID, required = false) UUID requestUserId,
        @Valid @RequestBody InterestUpdateRequest request
    ) {
        return ResponseEntity.ok(interestService.updateKeywords(interestId, requestUserId, request));
    }

    @Operation(summary = "관심사 물리 삭제", description = "관심사를 물리적으로 삭제합니다.")
    @DeleteMapping("/{interestId}")
    public ResponseEntity<Void> delete(@PathVariable UUID interestId) {
        interestService.delete(interestId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "관심사 구독", description = "관심사를 구독합니다.")
    @PostMapping("/{interestId}/subscriptions")
    public ResponseEntity<SubscriptionDto> subscribe(
        @PathVariable UUID interestId,
        @RequestHeader(HeaderConstants.REQUEST_USER_ID) UUID requestUserId
    ) {
        return ResponseEntity.ok(interestService.subscribe(interestId, requestUserId));
    }

    @Operation(summary = "관심사 구독 취소", description = "관심사 구독을 취소합니다.")
    @DeleteMapping("/{interestId}/subscriptions")
    public ResponseEntity<Void> unsubscribe(
        @PathVariable UUID interestId,
        @RequestHeader(HeaderConstants.REQUEST_USER_ID) UUID requestUserId
    ) {
        interestService.unsubscribe(interestId, requestUserId);
        return ResponseEntity.ok().build();
    }
}
