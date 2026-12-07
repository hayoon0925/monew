package com.sprint.monew.domain.user.dto;

import com.sprint.monew.domain.user.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * 사용자 응답. 비밀번호는 절대 포함하지 않는다.
 */
public record UserDto(
    @Schema(description = "사용자 ID") UUID id,
    @Schema(description = "이메일") String email,
    @Schema(description = "닉네임") String nickname,
    @Schema(description = "가입한 날짜") Instant createdAt
) {

    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getEmail(), user.getNickname(), user.getCreatedAt());
    }
}
