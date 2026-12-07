package com.sprint.monew.domain.user.service;

import com.sprint.monew.domain.user.dto.UserDto;
import com.sprint.monew.domain.user.dto.UserLoginRequest;
import com.sprint.monew.domain.user.dto.UserRegisterRequest;
import com.sprint.monew.domain.user.dto.UserUpdateRequest;
import com.sprint.monew.domain.user.entity.User;
import com.sprint.monew.domain.user.repository.UserRepository;
import com.sprint.monew.global.exception.ErrorCode;
import com.sprint.monew.global.exception.MonewException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserDto register(UserRegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new MonewException(ErrorCode.DUPLICATE_EMAIL).addDetail("email", request.email());
        }
        User user = new User(request.email(), request.nickname(),
            passwordEncoder.encode(request.password()));
        User saved = userRepository.save(user);
        log.info("회원가입 완료: userId={}", saved.getId());
        return UserDto.from(saved);
    }

    /**
     * 이메일이 없는 경우와 비밀번호가 틀린 경우를 같은 에러로 응답한다.
     * (어느 쪽이 틀렸는지 알려 주면 가입된 이메일을 알아낼 수 있으므로)
     */
    public UserDto login(UserLoginRequest request) {
        User user = userRepository.findByEmailAndDeletedAtIsNull(request.email())
            .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
            .orElseThrow(() -> new MonewException(ErrorCode.LOGIN_FAILED));
        return UserDto.from(user);
    }

    @Transactional
    public UserDto updateNickname(UUID userId, UUID requestUserId, UserUpdateRequest request) {
        User user = getActiveUser(userId);
        validateOwner(userId, requestUserId);
        user.updateNickname(request.nickname());
        return UserDto.from(user);
    }

    @Transactional
    public void softDelete(UUID userId, UUID requestUserId) {
        User user = getActiveUser(userId);
        validateOwner(userId, requestUserId);
        user.softDelete();
        log.info("사용자 논리 삭제: userId={}", userId);
    }

    /** 물리 삭제: 논리 삭제된 사용자도 대상. 구독·댓글·좋아요 등은 DB CASCADE로 함께 삭제 */
    @Transactional
    public void hardDelete(UUID userId, UUID requestUserId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> userNotFound(userId));
        validateOwner(userId, requestUserId);
        userRepository.delete(user);
        log.info("사용자 물리 삭제: userId={}", userId);
    }

    private User getActiveUser(UUID userId) {
        return userRepository.findByIdAndDeletedAtIsNull(userId)
            .orElseThrow(() -> userNotFound(userId));
    }

    /**
     * 명세서에 403(권한 없음)이 있으므로, 요청자 헤더가 왔다면 본인인지 확인한다.
     * (명세서상 이 API들의 헤더는 필수가 아니어서 헤더가 없으면 검사를 건너뛴다)
     */
    private void validateOwner(UUID userId, UUID requestUserId) {
        if (requestUserId != null && !requestUserId.equals(userId)) {
            throw new MonewException(ErrorCode.USER_FORBIDDEN)
                .addDetail("userId", userId)
                .addDetail("requestUserId", requestUserId);
        }
    }

    private MonewException userNotFound(UUID userId) {
        return new MonewException(ErrorCode.USER_NOT_FOUND).addDetail("userId", userId);
    }
}
