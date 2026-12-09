package com.sprint.monew.domain.article.repository;

import com.sprint.monew.domain.article.dto.ArticleOrderBy;
import com.sprint.monew.domain.article.dto.ArticleSearchCondition;
import com.sprint.monew.domain.article.entity.Article;
import com.sprint.monew.global.exception.ErrorCode;
import com.sprint.monew.global.exception.MonewException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;

/**
 * 기사 목록 동적 쿼리 + 커서 페이지네이션.
 * 원리는 관심사(InterestRepositoryImpl)와 같다: (정렬값, createdAt) 두 개로 다음 페이지 위치를 찾는다.
 */
@RequiredArgsConstructor
public class ArticleRepositoryImpl implements ArticleRepositoryCustom {

    private final EntityManager em;

    @Override
    public List<Article> searchByCursor(ArticleSearchCondition c) {
        Map<String, Object> params = new HashMap<>();
        StringBuilder jpql = new StringBuilder("select a from Article a where a.deletedAt is null");
        appendFilters(jpql, params, c);

        boolean asc = c.direction() == Sort.Direction.ASC;
        String field = "a." + c.orderBy().name();
        String op = asc ? ">" : "<";
        String dir = asc ? "asc" : "desc";

        if (c.cursor() != null) {
            params.put("cursor", parseCursor(c.orderBy(), c.cursor()));
            if (c.after() != null) {
                jpql.append(" and (").append(field).append(' ').append(op).append(" :cursor")
                    .append(" or (").append(field).append(" = :cursor and a.createdAt ")
                    .append(op).append(" :after))");
                params.put("after", c.after());
            } else {
                jpql.append(" and ").append(field).append(' ').append(op).append(" :cursor");
            }
        }
        jpql.append(" order by ").append(field).append(' ').append(dir)
            .append(", a.createdAt ").append(dir);

        TypedQuery<Article> query = em.createQuery(jpql.toString(), Article.class);
        params.forEach(query::setParameter);
        return query.setMaxResults(c.limit() + 1).getResultList();
    }

    @Override
    public long countByCondition(ArticleSearchCondition c) {
        Map<String, Object> params = new HashMap<>();
        StringBuilder jpql = new StringBuilder("select count(a) from Article a where a.deletedAt is null");
        appendFilters(jpql, params, c);

        TypedQuery<Long> query = em.createQuery(jpql.toString(), Long.class);
        params.forEach(query::setParameter);
        return query.getSingleResult();
    }

    /** 검색어, 관심사, 출처, 날짜 범위 필터 (값이 있는 것만 조건에 추가) */
    private void appendFilters(StringBuilder jpql, Map<String, Object> params, ArticleSearchCondition c) {
        if (c.keyword() != null && !c.keyword().isBlank()) {
            jpql.append(" and (lower(a.title) like :keyword or lower(a.summary) like :keyword)");
            params.put("keyword", "%" + c.keyword().trim().toLowerCase() + "%");
        }
        if (c.interestId() != null) {
            jpql.append(" and exists (select i from Article a2 join a2.interests i")
                .append(" where a2.id = a.id and i.id = :interestId)");
            params.put("interestId", c.interestId());
        }
        if (c.sources() != null && !c.sources().isEmpty()) {
            jpql.append(" and a.source in :sources");
            params.put("sources", c.sources());
        }
        if (c.publishDateFrom() != null) {
            jpql.append(" and a.publishDate >= :from");
            params.put("from", c.publishDateFrom());
        }
        if (c.publishDateTo() != null) {
            jpql.append(" and a.publishDate <= :to");
            params.put("to", c.publishDateTo());
        }
    }

    private Object parseCursor(ArticleOrderBy orderBy, String cursor) {
        try {
            return orderBy == ArticleOrderBy.publishDate ? Instant.parse(cursor) : Long.parseLong(cursor);
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new MonewException(ErrorCode.INVALID_CURSOR, e).addDetail("cursor", cursor);
        }
    }
}
