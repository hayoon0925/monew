package com.sprint.monew.domain.user.entity;

import com.sprint.monew.global.entity.BaseUpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "users")   // user는 PostgreSQL 예약어라 users 사용
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseUpdatableEntity {

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false, length = 20)
    private String nickname;

    @Column(nullable = false, length = 100)
    private String password;   // BCrypt 해시값

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public User(String email, String nickname, String encodedPassword) {
        this.email = email;
        this.nickname = nickname;
        this.password = encodedPassword;
    }

    public void updateNickname(String nickname) {
        this.nickname = nickname;
    }

    /** 논리 삭제: 데이터는 남기고 삭제 시각만 기록 */
    public void softDelete() {
        this.deletedAt = Instant.now();
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }
}
