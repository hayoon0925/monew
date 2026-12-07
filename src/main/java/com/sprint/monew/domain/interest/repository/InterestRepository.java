package com.sprint.monew.domain.interest.repository;

import com.sprint.monew.domain.interest.entity.Interest;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InterestRepository extends JpaRepository<Interest, UUID>, InterestRepositoryCustom {

    /** 유사 이름 검사용: 엔티티 전체가 아니라 이름만 가져온다 */
    @Query("select i.name from Interest i")
    List<String> findAllNames();
}
