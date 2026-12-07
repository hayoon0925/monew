package com.sprint.monew.domain.interest.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.sprint.monew.domain.interest.dto.InterestDto;
import com.sprint.monew.domain.interest.dto.InterestOrderBy;
import com.sprint.monew.domain.interest.dto.InterestRegisterRequest;
import com.sprint.monew.domain.interest.dto.InterestSearchCondition;
import com.sprint.monew.domain.interest.dto.InterestUpdateRequest;
import com.sprint.monew.domain.interest.dto.SubscriptionDto;
import com.sprint.monew.domain.interest.entity.Interest;
import com.sprint.monew.domain.interest.entity.Subscription;
import com.sprint.monew.domain.interest.repository.InterestRepository;
import com.sprint.monew.domain.interest.repository.SubscriptionRepository;
import com.sprint.monew.domain.user.entity.User;
import com.sprint.monew.domain.user.repository.UserRepository;
import com.sprint.monew.global.dto.CursorPageResponse;
import com.sprint.monew.global.exception.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class InterestServiceTest {

    @Mock
    private InterestRepository interestRepository;
    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private InterestService interestService;

    private UUID interestId;
    private UUID userId;
    private Interest interest;
    private User user;

    @BeforeEach
    void setUp() {
        interestId = UUID.randomUUID();
        userId = UUID.randomUUID();
        interest = withId(new Interest("경제", List.of("주식", "금리")), interestId);
        user = withId(new User("woody@monew.com", "우디", "pw"), userId);
    }

    private static <T> T withId(T entity, UUID id) {
        ReflectionTestUtils.setField(entity, "id", id);
        ReflectionTestUtils.setField(entity, "createdAt", Instant.now());
        return entity;
    }

    @Nested
    @DisplayName("등록")
    class Register {

        @Test
        @DisplayName("유사한 이름이 없으면 등록된다")
        void success() {
            given(interestRepository.findAllNames()).willReturn(List.of("스포츠"));
            given(interestRepository.save(any(Interest.class))).willReturn(interest);

            InterestDto result = interestService.register(
                new InterestRegisterRequest("경제", List.of("주식", "금리")));

            assertThat(result.name()).isEqualTo("경제");
            assertThat(result.keywords()).containsExactly("주식", "금리");
            assertThat(result.subscribedByMe()).isFalse();
        }

        @Test
        @DisplayName("80% 이상 유사한 이름이 있으면 SIMILAR_INTEREST_EXISTS")
        void similar() {
            given(interestRepository.findAllNames()).willReturn(List.of("인공지능"));

            assertThatThrownBy(() -> interestService.register(
                new InterestRegisterRequest("인공 지능", List.of("AI"))))
                .extracting("errorCode").isEqualTo(ErrorCode.SIMILAR_INTEREST_EXISTS);
            then(interestRepository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("목록 조회")
    class Search {

        private InterestSearchCondition cond(int limit) {
            return new InterestSearchCondition(null, InterestOrderBy.subscriberCount,
                Sort.Direction.DESC, null, null, limit);
        }

        @Test
        @DisplayName("limit보다 많이 조회되면 hasNext=true, 다음 커서를 채운다")
        void hasNext() {
            Interest second = withId(new Interest("스포츠", List.of("축구")), UUID.randomUUID());
            Interest third = withId(new Interest("여행", List.of("호텔")), UUID.randomUUID());
            interest.increaseSubscriberCount();
            interest.increaseSubscriberCount();
            second.increaseSubscriberCount();
            given(interestRepository.searchByCursor(any())).willReturn(List.of(interest, second, third));
            given(subscriptionRepository.findSubscribedInterestIds(eq(userId), anyCollection()))
                .willReturn(Set.of(interestId));
            given(interestRepository.countByKeyword(null)).willReturn(3L);

            CursorPageResponse<InterestDto> result = interestService.search(cond(2), userId);

            assertThat(result.content()).hasSize(2);
            assertThat(result.hasNext()).isTrue();
            assertThat(result.nextCursor()).isEqualTo("1");          // 두 번째(스포츠)의 구독자 수
            assertThat(result.nextAfter()).isEqualTo(second.getCreatedAt());
            assertThat(result.totalElements()).isEqualTo(3);
            assertThat(result.content().get(0).subscribedByMe()).isTrue();
            assertThat(result.content().get(1).subscribedByMe()).isFalse();
        }

        @Test
        @DisplayName("마지막 페이지면 hasNext=false, 커서는 null")
        void lastPage() {
            given(interestRepository.searchByCursor(any())).willReturn(List.of(interest));
            given(subscriptionRepository.findSubscribedInterestIds(eq(userId), anyCollection()))
                .willReturn(Set.of());
            given(interestRepository.countByKeyword(null)).willReturn(1L);

            CursorPageResponse<InterestDto> result = interestService.search(cond(10), userId);

            assertThat(result.hasNext()).isFalse();
            assertThat(result.nextCursor()).isNull();
            assertThat(result.nextAfter()).isNull();
        }

        @Test
        @DisplayName("결과가 없으면 구독 여부 조회를 하지 않는다")
        void empty() {
            given(interestRepository.searchByCursor(any())).willReturn(List.of());
            given(interestRepository.countByKeyword(null)).willReturn(0L);

            CursorPageResponse<InterestDto> result = interestService.search(cond(10), userId);

            assertThat(result.content()).isEmpty();
            then(subscriptionRepository).should(never()).findSubscribedInterestIds(any(), any());
        }
    }

    @Nested
    @DisplayName("수정/삭제")
    class UpdateDelete {

        @Test
        @DisplayName("키워드를 수정하면 중복은 제거된다")
        void updateKeywords() {
            given(interestRepository.findById(interestId)).willReturn(Optional.of(interest));
            given(subscriptionRepository.existsByUserIdAndInterestId(userId, interestId)).willReturn(true);

            InterestDto result = interestService.updateKeywords(interestId, userId,
                new InterestUpdateRequest(List.of("환율", "환율", "부동산")));

            assertThat(result.keywords()).containsExactly("환율", "부동산");
            assertThat(result.subscribedByMe()).isTrue();
        }

        @Test
        @DisplayName("없는 관심사를 수정하면 INTEREST_NOT_FOUND")
        void updateNotFound() {
            given(interestRepository.findById(interestId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> interestService.updateKeywords(interestId, null,
                new InterestUpdateRequest(List.of("환율"))))
                .extracting("errorCode").isEqualTo(ErrorCode.INTEREST_NOT_FOUND);
        }

        @Test
        @DisplayName("삭제하면 repository.delete가 호출된다")
        void delete() {
            given(interestRepository.findById(interestId)).willReturn(Optional.of(interest));

            interestService.delete(interestId);

            then(interestRepository).should().delete(interest);
        }
    }

    @Nested
    @DisplayName("구독")
    class Subscribe {

        @Test
        @DisplayName("구독하면 구독자 수가 1 늘어난다")
        void subscribe() {
            given(userRepository.findByIdAndDeletedAtIsNull(userId)).willReturn(Optional.of(user));
            given(interestRepository.findById(interestId)).willReturn(Optional.of(interest));
            given(subscriptionRepository.existsByUserIdAndInterestId(userId, interestId)).willReturn(false);
            given(subscriptionRepository.save(any(Subscription.class)))
                .willAnswer(inv -> withId(inv.getArgument(0), UUID.randomUUID()));

            SubscriptionDto result = interestService.subscribe(interestId, userId);

            assertThat(result.interestId()).isEqualTo(interestId);
            assertThat(result.interestSubscriberCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("이미 구독했으면 ALREADY_SUBSCRIBED")
        void alreadySubscribed() {
            given(userRepository.findByIdAndDeletedAtIsNull(userId)).willReturn(Optional.of(user));
            given(interestRepository.findById(interestId)).willReturn(Optional.of(interest));
            given(subscriptionRepository.existsByUserIdAndInterestId(userId, interestId)).willReturn(true);

            assertThatThrownBy(() -> interestService.subscribe(interestId, userId))
                .extracting("errorCode").isEqualTo(ErrorCode.ALREADY_SUBSCRIBED);
        }

        @Test
        @DisplayName("사용자가 없으면 USER_NOT_FOUND")
        void userNotFound() {
            given(userRepository.findByIdAndDeletedAtIsNull(userId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> interestService.subscribe(interestId, userId))
                .extracting("errorCode").isEqualTo(ErrorCode.USER_NOT_FOUND);
        }

        @Test
        @DisplayName("구독 취소하면 구독자 수가 1 줄어든다")
        void unsubscribe() {
            interest.increaseSubscriberCount();
            Subscription subscription = new Subscription(user, interest);
            given(interestRepository.findById(interestId)).willReturn(Optional.of(interest));
            given(subscriptionRepository.findByUserIdAndInterestId(userId, interestId))
                .willReturn(Optional.of(subscription));

            interestService.unsubscribe(interestId, userId);

            then(subscriptionRepository).should().delete(subscription);
            assertThat(interest.getSubscriberCount()).isZero();
        }

        @Test
        @DisplayName("구독하지 않은 관심사를 취소하면 SUBSCRIPTION_NOT_FOUND")
        void unsubscribeNotFound() {
            given(interestRepository.findById(interestId)).willReturn(Optional.of(interest));
            given(subscriptionRepository.findByUserIdAndInterestId(userId, interestId))
                .willReturn(Optional.empty());

            assertThatThrownBy(() -> interestService.unsubscribe(interestId, userId))
                .extracting("errorCode").isEqualTo(ErrorCode.SUBSCRIPTION_NOT_FOUND);
        }
    }
}
