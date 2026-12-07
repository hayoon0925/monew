package com.sprint.monew.domain.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sprint.monew.domain.user.dto.UserDto;
import com.sprint.monew.domain.user.dto.UserLoginRequest;
import com.sprint.monew.domain.user.dto.UserRegisterRequest;
import com.sprint.monew.domain.user.dto.UserUpdateRequest;
import com.sprint.monew.domain.user.service.UserService;
import com.sprint.monew.global.exception.ErrorCode;
import com.sprint.monew.global.exception.MonewException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 컨트롤러만 띄워서 요청/응답 형식, 상태 코드, 검증을 테스트한다. 서비스는 가짜(Mock).
 */
@WebMvcTest(UserController.class)
class UserControllerTest {

    private static final String HEADER = "Monew-Request-User-ID";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    private final UUID userId = UUID.randomUUID();
    private final UserDto userDto = new UserDto(userId, "woody@monew.com", "우디", Instant.now());

    @Test
    @DisplayName("회원가입 성공 시 201")
    void registerSuccess() throws Exception {
        UserRegisterRequest request = new UserRegisterRequest("woody@monew.com", "우디", "monew1!");
        given(userService.register(any())).willReturn(userDto);

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(userId.toString()))
            .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("회원가입 시 비밀번호가 6자 미만이면 400")
    void registerInvalidPassword() throws Exception {
        UserRegisterRequest request = new UserRegisterRequest("woody@monew.com", "우디", "123");

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details.password").exists());
    }

    @Test
    @DisplayName("회원가입 시 이메일 형식이 틀리면 400")
    void registerInvalidEmail() throws Exception {
        UserRegisterRequest request = new UserRegisterRequest("not-email", "우디", "monew1!");

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("이메일 중복 시 409")
    void registerDuplicate() throws Exception {
        UserRegisterRequest request = new UserRegisterRequest("woody@monew.com", "우디", "monew1!");
        given(userService.register(any())).willThrow(new MonewException(ErrorCode.DUPLICATE_EMAIL));

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("로그인 성공 시 200")
    void loginSuccess() throws Exception {
        given(userService.login(any())).willReturn(userDto);

        mockMvc.perform(post("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new UserLoginRequest("woody@monew.com", "monew1!"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("woody@monew.com"));
    }

    @Test
    @DisplayName("로그인 실패 시 401")
    void loginFail() throws Exception {
        given(userService.login(any())).willThrow(new MonewException(ErrorCode.LOGIN_FAILED));

        mockMvc.perform(post("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new UserLoginRequest("woody@monew.com", "wrong"))))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("닉네임 수정 성공 시 200")
    void updateSuccess() throws Exception {
        UserDto updated = new UserDto(userId, "woody@monew.com", "버즈", Instant.now());
        given(userService.updateNickname(eq(userId), eq(userId), any(UserUpdateRequest.class)))
            .willReturn(updated);

        mockMvc.perform(patch("/api/users/{userId}", userId)
                .header(HEADER, userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UserUpdateRequest("버즈"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nickname").value("버즈"));
    }

    @Test
    @DisplayName("다른 사용자가 수정하면 403")
    void updateForbidden() throws Exception {
        UUID other = UUID.randomUUID();
        given(userService.updateNickname(eq(userId), eq(other), any()))
            .willThrow(new MonewException(ErrorCode.USER_FORBIDDEN));

        mockMvc.perform(patch("/api/users/{userId}", userId)
                .header(HEADER, other)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UserUpdateRequest("버즈"))))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("논리 삭제 성공 시 204")
    void softDelete() throws Exception {
        mockMvc.perform(delete("/api/users/{userId}", userId).header(HEADER, userId))
            .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("없는 사용자 삭제 시 404")
    void softDeleteNotFound() throws Exception {
        willThrow(new MonewException(ErrorCode.USER_NOT_FOUND))
            .given(userService).softDelete(eq(userId), any());

        mockMvc.perform(delete("/api/users/{userId}", userId))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("물리 삭제 성공 시 204")
    void hardDelete() throws Exception {
        mockMvc.perform(delete("/api/users/{userId}/hard", userId).header(HEADER, userId))
            .andExpect(status().isNoContent());
    }
}
