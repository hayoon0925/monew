package com.sprint.monew.domain.user.repository;

import com.sprint.monew.domain.user.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    /** 이메일은 탈퇴(논리 삭제)한 사용자까지 포함해 중복 검사 (DB에 UNIQUE 제약이 있으므로) */
    boolean existsByEmail(String email);

    /** 활성 사용자만 조회 */
    Optional<User> findByEmailAndDeletedAtIsNull(String email);

    Optional<User> findByIdAndDeletedAtIsNull(UUID id);
}
