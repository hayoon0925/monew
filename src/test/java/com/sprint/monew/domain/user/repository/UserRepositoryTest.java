package com.sprint.monew.domain.user.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.monew.domain.user.entity.User;
import com.sprint.monew.global.config.JpaConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * 실제 DB(H2)에 저장/조회해서 쿼리 메서드와 Auditing(createdAt 자동 입력)을 검증한다.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(JpaConfig.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("저장하면 id와 createdAt이 자동으로 채워진다")
    void save() {
        User saved = userRepository.save(new User("woody@monew.com", "우디", "pw"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("논리 삭제된 사용자는 활성 사용자 조회에서 제외된다")
    void excludeDeleted() {
        User user = userRepository.save(new User("buzz@monew.com", "버즈", "pw"));
        user.softDelete();
        userRepository.flush();

        assertThat(userRepository.findByIdAndDeletedAtIsNull(user.getId())).isEmpty();
        assertThat(userRepository.findByEmailAndDeletedAtIsNull("buzz@monew.com")).isEmpty();
        assertThat(userRepository.findById(user.getId())).isPresent();
    }

    @Test
    @DisplayName("이메일 중복 검사는 논리 삭제된 사용자도 포함한다")
    void existsByEmailIncludesDeleted() {
        User user = userRepository.save(new User("rex@monew.com", "렉스", "pw"));
        user.softDelete();
        userRepository.flush();

        assertThat(userRepository.existsByEmail("rex@monew.com")).isTrue();
        assertThat(userRepository.existsByEmail("none@monew.com")).isFalse();
    }
}
