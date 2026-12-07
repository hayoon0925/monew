package com.sprint.monew.domain.user.controller;

import com.sprint.monew.domain.user.dto.UserDto;
import com.sprint.monew.domain.user.dto.UserLoginRequest;
import com.sprint.monew.domain.user.dto.UserRegisterRequest;
import com.sprint.monew.domain.user.dto.UserUpdateRequest;
import com.sprint.monew.domain.user.service.UserService;
import com.sprint.monew.global.constant.HeaderConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "사용자 관리", description = "사용자 관련 API")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "회원가입", description = "새로운 사용자를 등록합니다.")
    @PostMapping
    public ResponseEntity<UserDto> register(@Valid @RequestBody UserRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.register(request));
    }

    @Operation(summary = "로그인", description = "사용자 로그인을 처리합니다.")
    @PostMapping("/login")
    public ResponseEntity<UserDto> login(@Valid @RequestBody UserLoginRequest request) {
        return ResponseEntity.ok(userService.login(request));
    }

    @Operation(summary = "사용자 정보 수정", description = "사용자의 닉네임을 수정합니다.")
    @PatchMapping("/{userId}")
    public ResponseEntity<UserDto> update(
        @PathVariable UUID userId,
        @RequestHeader(value = HeaderConstants.REQUEST_USER_ID, required = false) UUID requestUserId,
        @Valid @RequestBody UserUpdateRequest request
    ) {
        return ResponseEntity.ok(userService.updateNickname(userId, requestUserId, request));
    }

    @Operation(summary = "사용자 논리 삭제", description = "사용자를 논리적으로 삭제합니다.")
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> delete(
        @PathVariable UUID userId,
        @RequestHeader(value = HeaderConstants.REQUEST_USER_ID, required = false) UUID requestUserId
    ) {
        userService.softDelete(userId, requestUserId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "사용자 물리 삭제", description = "사용자를 물리적으로 삭제합니다.")
    @DeleteMapping("/{userId}/hard")
    public ResponseEntity<Void> hardDelete(
        @PathVariable UUID userId,
        @RequestHeader(value = HeaderConstants.REQUEST_USER_ID, required = false) UUID requestUserId
    ) {
        userService.hardDelete(userId, requestUserId);
        return ResponseEntity.noContent().build();
    }
}
