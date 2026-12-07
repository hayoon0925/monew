package com.sprint.monew.domain.interest.repository;

import com.sprint.monew.domain.interest.entity.Subscription;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    boolean existsByUserIdAndInterestId(UUID userId, UUID interestId);

    Optional<Subscription> findByUserIdAndInterestId(UUID userId, UUID interestId);

    /** 목록 조회 시 "내가 구독했는지"를 한 번의 쿼리로 확인 (관심사마다 쿼리하면 N+1 문제) */
    @Query("select s.interest.id from Subscription s "
        + "where s.user.id = :userId and s.interest.id in :interestIds")
    Set<UUID> findSubscribedInterestIds(@Param("userId") UUID userId,
        @Param("interestIds") Collection<UUID> interestIds);

    /** 활동 내역(8단계), 알림(7단계)에서 사용 */
    List<Subscription> findAllByUserId(UUID userId);
}
