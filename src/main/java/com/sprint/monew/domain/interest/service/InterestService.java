package com.sprint.monew.domain.interest.service;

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
import com.sprint.monew.global.exception.MonewException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InterestService {

    private final InterestRepository interestRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;

    @Transactional
    public InterestDto register(InterestRegisterRequest request) {
        validateNotSimilar(request.name());
        Interest saved = interestRepository.save(new Interest(request.name().trim(), request.keywords()));
        log.info("관심사 등록: interestId={}, name={}", saved.getId(), saved.getName());
        return InterestDto.of(saved, false);
    }

    public CursorPageResponse<InterestDto> search(InterestSearchCondition condition, UUID requestUserId) {
        List<Interest> fetched = interestRepository.searchByCursor(condition);

        boolean hasNext = fetched.size() > condition.limit();
        List<Interest> page = hasNext ? fetched.subList(0, condition.limit()) : fetched;

        Set<UUID> subscribedIds = page.isEmpty() ? Set.of()
            : subscriptionRepository.findSubscribedInterestIds(
                requestUserId, page.stream().map(Interest::getId).toList());

        List<InterestDto> content = page.stream()
            .map(i -> InterestDto.of(i, subscribedIds.contains(i.getId())))
            .toList();

        Interest last = hasNext ? page.get(page.size() - 1) : null;
        return new CursorPageResponse<>(
            content,
            last == null ? null : cursorValue(last, condition.orderBy()),
            last == null ? null : last.getCreatedAt(),
            content.size(),
            interestRepository.countByKeyword(condition.keyword()),
            hasNext
        );
    }

    @Transactional
    public InterestDto updateKeywords(UUID interestId, UUID requestUserId, InterestUpdateRequest request) {
        Interest interest = getInterest(interestId);
        interest.updateKeywords(request.keywords());
        boolean subscribed = requestUserId != null
            && subscriptionRepository.existsByUserIdAndInterestId(requestUserId, interestId);
        return InterestDto.of(interest, subscribed);
    }

    @Transactional
    public void delete(UUID interestId) {
        Interest interest = getInterest(interestId);
        interestRepository.delete(interest);
        log.info("관심사 삭제: interestId={}", interestId);
    }

    @Transactional
    public SubscriptionDto subscribe(UUID interestId, UUID userId) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
            .orElseThrow(() -> new MonewException(ErrorCode.USER_NOT_FOUND).addDetail("userId", userId));
        Interest interest = getInterest(interestId);

        if (subscriptionRepository.existsByUserIdAndInterestId(userId, interestId)) {
            throw new MonewException(ErrorCode.ALREADY_SUBSCRIBED)
                .addDetail("interestId", interestId);
        }

        Subscription subscription = subscriptionRepository.save(new Subscription(user, interest));
        interest.increaseSubscriberCount();
        return SubscriptionDto.from(subscription);
    }

    @Transactional
    public void unsubscribe(UUID interestId, UUID userId) {
        Interest interest = getInterest(interestId);
        Subscription subscription = subscriptionRepository.findByUserIdAndInterestId(userId, interestId)
            .orElseThrow(() -> new MonewException(ErrorCode.SUBSCRIPTION_NOT_FOUND)
                .addDetail("interestId", interestId));
        subscriptionRepository.delete(subscription);
        interest.decreaseSubscriberCount();
    }

    /** 기존 관심사 이름과 80% 이상 비슷하면 409 */
    private void validateNotSimilar(String name) {
        interestRepository.findAllNames().stream()
            .filter(existing -> SimilarityChecker.isSimilar(existing, name))
            .findFirst()
            .ifPresent(existing -> {
                throw new MonewException(ErrorCode.SIMILAR_INTEREST_EXISTS)
                    .addDetail("name", name)
                    .addDetail("similarTo", existing);
            });
    }

    private Interest getInterest(UUID interestId) {
        return interestRepository.findById(interestId)
            .orElseThrow(() -> new MonewException(ErrorCode.INTEREST_NOT_FOUND)
                .addDetail("interestId", interestId));
    }

    private String cursorValue(Interest interest, InterestOrderBy orderBy) {
        return orderBy == InterestOrderBy.name
            ? interest.getName()
            : String.valueOf(interest.getSubscriberCount());
    }
}
