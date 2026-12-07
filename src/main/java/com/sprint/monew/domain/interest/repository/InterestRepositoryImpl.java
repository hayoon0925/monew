package com.sprint.monew.domain.interest.repository;

import com.sprint.monew.domain.interest.dto.InterestOrderBy;
import com.sprint.monew.domain.interest.dto.InterestSearchCondition;
import com.sprint.monew.domain.interest.entity.Interest;
import com.sprint.monew.global.exception.ErrorCode;
import com.sprint.monew.global.exception.MonewException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;

/**
 * 커서 페이지네이션 동작 원리
 * <pre>
 * 정렬: 구독자 수 DESC 인 경우
 *   1페이지: 커서 없음 → 처음부터 limit+1개
 *   2페이지: cursor=마지막 요소의 구독자 수, after=마지막 요소의 createdAt
 *     → (구독자 수 < cursor) OR (구독자 수 = cursor AND createdAt < after)
 *   구독자 수가 같은 관심사가 여러 개여도 createdAt으로 순서가 갈리므로 빠지거나 겹치지 않는다.
 * </pre>
 * OFFSET 방식과 달리 앞 페이지를 건너뛰며 세지 않아서, 데이터가 많아도 속도가 일정하다.
 */
@RequiredArgsConstructor
public class InterestRepositoryImpl implements InterestRepositoryCustom {

    private static final String KEYWORD_FILTER =
        " and (lower(i.name) like :keyword"
            + " or exists (select k from Interest i2 join i2.keywords k"
            + " where i2.id = i.id and lower(k) like :keyword))";

    private final EntityManager em;

    @Override
    public List<Interest> searchByCursor(InterestSearchCondition c) {
        boolean asc = c.direction() == Sort.Direction.ASC;
        String field = c.orderBy() == InterestOrderBy.name ? "i.name" : "i.subscriberCount";
        String op = asc ? ">" : "<";
        String dir = asc ? "asc" : "desc";

        StringBuilder jpql = new StringBuilder("select i from Interest i where 1 = 1");
        if (hasText(c.keyword())) {
            jpql.append(KEYWORD_FILTER);
        }
        if (c.cursor() != null) {
            if (c.after() != null) {
                jpql.append(" and (").append(field).append(' ').append(op).append(" :cursor")
                    .append(" or (").append(field).append(" = :cursor and i.createdAt ")
                    .append(op).append(" :after))");
            } else {
                jpql.append(" and ").append(field).append(' ').append(op).append(" :cursor");
            }
        }
        jpql.append(" order by ").append(field).append(' ').append(dir)
            .append(", i.createdAt ").append(dir);

        TypedQuery<Interest> query = em.createQuery(jpql.toString(), Interest.class);
        if (hasText(c.keyword())) {
            query.setParameter("keyword", likePattern(c.keyword()));
        }
        if (c.cursor() != null) {
            query.setParameter("cursor", parseCursor(c.orderBy(), c.cursor()));
            if (c.after() != null) {
                query.setParameter("after", c.after());
            }
        }
        return query.setMaxResults(c.limit() + 1).getResultList();
    }

    @Override
    public long countByKeyword(String keyword) {
        StringBuilder jpql = new StringBuilder("select count(i) from Interest i where 1 = 1");
        if (hasText(keyword)) {
            jpql.append(KEYWORD_FILTER);
        }
        TypedQuery<Long> query = em.createQuery(jpql.toString(), Long.class);
        if (hasText(keyword)) {
            query.setParameter("keyword", likePattern(keyword));
        }
        return query.getSingleResult();
    }

    /** 커서는 문자열로 오므로 정렬 기준에 맞는 타입으로 변환 */
    private Object parseCursor(InterestOrderBy orderBy, String cursor) {
        if (orderBy == InterestOrderBy.name) {
            return cursor;
        }
        try {
            return Long.parseLong(cursor);
        } catch (NumberFormatException e) {
            throw new MonewException(ErrorCode.INVALID_CURSOR, e).addDetail("cursor", cursor);
        }
    }

    private String likePattern(String keyword) {
        return "%" + keyword.trim().toLowerCase() + "%";
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
