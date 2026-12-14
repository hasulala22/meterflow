package com.meterflow.metering;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface UsageEventRepository extends JpaRepository<UsageEvent, Long> {
    boolean existsByIdempotencyKey(String idempotencyKey);

    List<UsageEvent> findBySubscriptionId(Long subscriptionId);

    @Query("SELECT COALESCE(SUM(u.quantity), 0) FROM UsageEvent u WHERE u.subscriptionId = :subscriptionId")
    long sumQuantityBySubscriptionId(Long subscriptionId);

    @Query("SELECT COUNT(u) FROM UsageEvent u WHERE u.subscriptionId = :subscriptionId")
    long countEventsBySubscriptionId(Long subscriptionId);

    @Query("SELECT COALESCE(MAX(u.quantity), 0) FROM UsageEvent u WHERE u.subscriptionId = :subscriptionId")
    long maxQuantityBySubscriptionId(Long subscriptionId);

    @Query("SELECT COUNT(DISTINCT u.distinctKey) FROM UsageEvent u WHERE u.subscriptionId = :subscriptionId AND u.distinctKey IS NOT NULL")
    long countDistinctBySubscriptionId(Long subscriptionId);

    Optional<UsageEvent> findTopBySubscriptionIdOrderByEventTimestampDesc(Long subscriptionId);
}