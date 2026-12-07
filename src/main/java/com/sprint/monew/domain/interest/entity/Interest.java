package com.sprint.monew.domain.interest.entity;

import com.sprint.monew.global.entity.BaseUpdatableEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "interests")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Interest extends BaseUpdatableEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    /** 키워드는 별도 엔티티 없이 interest_keywords 테이블에 값으로만 저장 */
    @ElementCollection
    @CollectionTable(name = "interest_keywords", joinColumns = @JoinColumn(name = "interest_id"))
    @Column(name = "keyword", nullable = false, length = 100)
    private List<String> keywords = new ArrayList<>();

    @Column(name = "subscriber_count", nullable = false)
    private long subscriberCount;

    public Interest(String name, List<String> keywords) {
        this.name = name;
        updateKeywords(keywords);
    }

    /** 중복 키워드는 제거하고 순서는 유지 (DB에 (interest_id, keyword) PK가 있으므로) */
    public void updateKeywords(List<String> newKeywords) {
        this.keywords.clear();
        newKeywords.stream()
            .map(String::trim)
            .filter(k -> !k.isEmpty())
            .distinct()
            .forEach(this.keywords::add);
    }

    public void increaseSubscriberCount() {
        this.subscriberCount++;
    }

    public void decreaseSubscriberCount() {
        if (this.subscriberCount > 0) {
            this.subscriberCount--;
        }
    }
}
