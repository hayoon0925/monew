package com.sprint.monew.domain.interest.repository;

import com.sprint.monew.domain.interest.dto.InterestSearchCondition;
import com.sprint.monew.domain.interest.entity.Interest;
import java.util.List;

/**
 * 조건이 동적으로 바뀌는 커서 조회는 메서드 이름 쿼리로 만들 수 없어서 직접 구현한다.
 * 구현체 이름을 "InterestRepositoryImpl"로 지으면 Spring Data가 자동으로 연결해 준다.
 */
public interface InterestRepositoryCustom {

    /** 조건에 맞는 관심사를 limit + 1개 조회 (1개 더 가져와서 다음 페이지가 있는지 판단) */
    List<Interest> searchByCursor(InterestSearchCondition condition);

    /** 커서와 무관하게 검색어 조건에 맞는 전체 개수 */
    long countByKeyword(String keyword);
}
