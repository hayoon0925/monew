package com.sprint.monew.domain.interest.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sprint.monew.domain.interest.dto.InterestOrderBy;
import com.sprint.monew.domain.interest.dto.InterestSearchCondition;
import com.sprint.monew.domain.interest.entity.Interest;
import com.sprint.monew.domain.interest.entity.Subscription;
import com.sprint.monew.domain.user.entity.User;
import com.sprint.monew.domain.user.repository.UserRepository;
import com.sprint.monew.global.config.JpaConfig;
import com.sprint.monew.global.exception.MonewException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@Import(JpaConfig.class)
class InterestRepositoryTest {

    @Autowired
    private InterestRepository interestRepository;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Autowired
    private UserRepository userRepository;

    private Interest economy;   // 구독자 3
    private Interest sports;    // 구독자 1
    private Interest ai;        // 구독자 2
    private Interest travel;    // 구독자 0

    @BeforeEach
    void setUp() {
        economy = save("경제", List.of("주식", "금리"), 3);
        sports = save("스포츠", List.of("축구", "야구"), 1);
        ai = save("인공지능", List.of("AI", "머신러닝"), 2);
        travel = save("여행", List.of("항공", "호텔"), 0);
        interestRepository.flush();
    }

    private Interest save(String name, List<String> keywords, int subscribers) {
        Interest interest = new Interest(name, keywords);
        for (int i = 0; i < subscribers; i++) {
            interest.increaseSubscriberCount();
        }
        return interestRepository.save(interest);
    }

    private InterestSearchCondition cond(String keyword, InterestOrderBy orderBy, Sort.Direction dir,
        String cursor, java.time.Instant after, int limit) {
        return new InterestSearchCondition(keyword, orderBy, dir, cursor, after, limit);
    }

    @Test
    @DisplayName("구독자 수 내림차순으로 정렬하고 limit+1개를 가져온다")
    void orderBySubscriberDesc() {
        List<Interest> result = interestRepository.searchByCursor(
            cond(null, InterestOrderBy.subscriberCount, Sort.Direction.DESC, null, null, 2));

        assertThat(result).extracting(Interest::getName)
            .containsExactly("경제", "인공지능", "스포츠");   // 2 + 1개
    }

    @Test
    @DisplayName("커서를 넘기면 그 다음 데이터부터 가져온다")
    void nextPageBySubscriber() {
        // 1페이지 마지막 = 인공지능(구독자 2)
        List<Interest> result = interestRepository.searchByCursor(
            cond(null, InterestOrderBy.subscriberCount, Sort.Direction.DESC,
                "2", ai.getCreatedAt(), 2));

        assertThat(result).extracting(Interest::getName)
            .containsExactly("스포츠", "여행");
    }

    @Test
    @DisplayName("이름 오름차순 + 커서")
    void orderByNameAscWithCursor() {
        List<Interest> first = interestRepository.searchByCursor(
            cond(null, InterestOrderBy.name, Sort.Direction.ASC, null, null, 10));
        List<String> names = first.stream().map(Interest::getName).toList();
        assertThat(names).isSorted();

        String cursor = names.get(1);
        Interest cursorInterest = first.get(1);
        List<Interest> next = interestRepository.searchByCursor(
            cond(null, InterestOrderBy.name, Sort.Direction.ASC, cursor, cursorInterest.getCreatedAt(), 10));

        assertThat(next).extracting(Interest::getName).containsExactlyElementsOf(names.subList(2, 4));
    }

    @Test
    @DisplayName("검색어는 관심사 이름 또는 키워드에서 찾는다")
    void searchByKeyword() {
        List<Interest> byName = interestRepository.searchByCursor(
            cond("경제", InterestOrderBy.name, Sort.Direction.ASC, null, null, 10));
        List<Interest> byKeyword = interestRepository.searchByCursor(
            cond("머신", InterestOrderBy.name, Sort.Direction.ASC, null, null, 10));
        List<Interest> caseInsensitive = interestRepository.searchByCursor(
            cond("ai", InterestOrderBy.name, Sort.Direction.ASC, null, null, 10));

        assertThat(byName).extracting(Interest::getName).containsExactly("경제");
        assertThat(byKeyword).extracting(Interest::getName).containsExactly("인공지능");
        assertThat(caseInsensitive).extracting(Interest::getName).containsExactly("인공지능");
    }

    @Test
    @DisplayName("전체 개수는 검색어 조건만 반영한다")
    void count() {
        assertThat(interestRepository.countByKeyword(null)).isEqualTo(4);
        assertThat(interestRepository.countByKeyword("축구")).isEqualTo(1);
    }

    @Test
    @DisplayName("구독자 수 정렬에서 숫자가 아닌 커서는 예외")
    void invalidCursor() {
        assertThatThrownBy(() -> interestRepository.searchByCursor(
            cond(null, InterestOrderBy.subscriberCount, Sort.Direction.DESC, "abc", null, 10)))
            .isInstanceOf(MonewException.class);
    }

    @Test
    @DisplayName("내가 구독한 관심사 ID만 한 번에 조회한다")
    void findSubscribedInterestIds() {
        User user = userRepository.save(new User("woody@monew.com", "우디", "pw"));
        subscriptionRepository.save(new Subscription(user, economy));
        subscriptionRepository.save(new Subscription(user, ai));

        Set<UUID> ids = subscriptionRepository.findSubscribedInterestIds(
            user.getId(), List.of(economy.getId(), sports.getId(), ai.getId()));

        assertThat(ids).containsExactlyInAnyOrder(economy.getId(), ai.getId());
    }

    @Test
    @DisplayName("이름 목록만 조회한다")
    void findAllNames() {
        assertThat(interestRepository.findAllNames())
            .containsExactlyInAnyOrder("경제", "스포츠", "인공지능", "여행");
    }
}
