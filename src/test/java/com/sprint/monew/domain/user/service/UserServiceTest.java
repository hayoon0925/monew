package com.sprint.monew.domain.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.sprint.monew.domain.user.dto.UserDto;
import com.sprint.monew.domain.user.dto.UserLoginRequest;
import com.sprint.monew.domain.user.dto.UserRegisterRequest;
import com.sprint.monew.domain.user.dto.UserUpdateRequest;
import com.sprint.monew.domain.user.entity.User;
import com.sprint.monew.domain.user.repository.UserRepository;
import com.sprint.monew.global.exception.ErrorCode;
import com.sprint.monew.global.exception.MonewException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private UUID userId;
    private User user;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        user = new User("woody@monew.com", "우디", "encoded-pw");
        ReflectionTestUtils.setField(user, "id", userId);
    }

    @Nested
    @DisplayName("회원가입")
    class Register {

        @Test
        @DisplayName("성공하면 비밀번호를 암호화해서 저장하고 UserDto를 반환한다")
        void success() {
            UserRegisterRequest request = new UserRegisterRequest("woody@monew.com", "우디", "monew1!");
            given(userRepository.existsByEmail(request.email())).willReturn(false);
            given(passwordEncoder.encode("monew1!")).willReturn("encoded-pw");
            given(userRepository.save(any(User.class))).willReturn(user);

            UserDto result = userService.register(request);

            assertThat(result.id()).isEqualTo(userId);
            assertThat(result.email()).isEqualTo("woody@monew.com");
            then(passwordEncoder).should().encode("monew1!");
        }

        @Test
        @DisplayName("이메일이 중복되면 DUPLICATE_EMAIL 예외가 발생한다")
        void duplicateEmail() {
            UserRegisterRequest request = new UserRegisterRequest("woody@monew.com", "우디", "monew1!");
            given(userRepository.existsByEmail(request.email())).willReturn(true);

            assertThatThrownBy(() -> userService.register(request))
                .isInstanceOf(MonewException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_EMAIL);
            then(userRepository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("로그인")
    class Login {

        @Test
        @DisplayName("이메일과 비밀번호가 맞으면 UserDto를 반환한다")
        void success() {
            given(userRepository.findByEmailAndDeletedAtIsNull("woody@monew.com"))
                .willReturn(Optional.of(user));
            given(passwordEncoder.matches("monew1!", "encoded-pw")).willReturn(true);

            UserDto result = userService.login(new UserLoginRequest("woody@monew.com", "monew1!"));

            assertThat(result.id()).isEqualTo(userId);
        }

        @Test
        @DisplayName("비밀번호가 틀리면 LOGIN_FAILED 예외가 발생한다")
        void wrongPassword() {
            given(userRepository.findByEmailAndDeletedAtIsNull("woody@monew.com"))
                .willReturn(Optional.of(user));
            given(passwordEncoder.matches("wrong", "encoded-pw")).willReturn(false);

            assertThatThrownBy(() -> userService.login(new UserLoginRequest("woody@monew.com", "wrong")))
                .extracting("errorCode").isEqualTo(ErrorCode.LOGIN_FAILED);
        }

        @Test
        @DisplayName("이메일이 없으면 LOGIN_FAILED 예외가 발생한다")
        void noEmail() {
            given(userRepository.findByEmailAndDeletedAtIsNull("none@monew.com"))
                .willReturn(Optional.empty());

            assertThatThrownBy(() -> userService.login(new UserLoginRequest("none@monew.com", "monew1!")))
                .extracting("errorCode").isEqualTo(ErrorCode.LOGIN_FAILED);
        }
    }

    @Nested
    @DisplayName("닉네임 수정")
    class Update {

        @Test
        @DisplayName("본인이면 닉네임이 바뀐다")
        void success() {
            given(userRepository.findByIdAndDeletedAtIsNull(userId)).willReturn(Optional.of(user));

            UserDto result = userService.updateNickname(userId, userId, new UserUpdateRequest("버즈"));

            assertThat(result.nickname()).isEqualTo("버즈");
        }

        @Test
        @DisplayName("요청 헤더가 없어도 수정된다")
        void successWithoutHeader() {
            given(userRepository.findByIdAndDeletedAtIsNull(userId)).willReturn(Optional.of(user));

            UserDto result = userService.updateNickname(userId, null, new UserUpdateRequest("버즈"));

            assertThat(result.nickname()).isEqualTo("버즈");
        }

        @Test
        @DisplayName("다른 사람이 요청하면 USER_FORBIDDEN 예외가 발생한다")
        void forbidden() {
            given(userRepository.findByIdAndDeletedAtIsNull(userId)).willReturn(Optional.of(user));

            assertThatThrownBy(() ->
                userService.updateNickname(userId, UUID.randomUUID(), new UserUpdateRequest("버즈")))
                .extracting("errorCode").isEqualTo(ErrorCode.USER_FORBIDDEN);
        }

        @Test
        @DisplayName("사용자가 없으면 USER_NOT_FOUND 예외가 발생한다")
        void notFound() {
            given(userRepository.findByIdAndDeletedAtIsNull(userId)).willReturn(Optional.empty());

            assertThatThrownBy(() ->
                userService.updateNickname(userId, userId, new UserUpdateRequest("버즈")))
                .extracting("errorCode").isEqualTo(ErrorCode.USER_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("삭제")
    class Delete {

        @Test
        @DisplayName("논리 삭제하면 deletedAt이 기록된다")
        void softDelete() {
            given(userRepository.findByIdAndDeletedAtIsNull(userId)).willReturn(Optional.of(user));

            userService.softDelete(userId, userId);

            assertThat(user.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("물리 삭제하면 repository.delete가 호출된다")
        void hardDelete() {
            given(userRepository.findById(userId)).willReturn(Optional.of(user));

            userService.hardDelete(userId, userId);

            then(userRepository).should().delete(user);
        }

        @Test
        @DisplayName("물리 삭제 대상이 없으면 USER_NOT_FOUND 예외가 발생한다")
        void hardDeleteNotFound() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> userService.hardDelete(userId, userId))
                .extracting("errorCode").isEqualTo(ErrorCode.USER_NOT_FOUND);
        }
    }
}
