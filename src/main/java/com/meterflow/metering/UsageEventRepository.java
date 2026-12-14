package com.meterflow.metering;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UsageEventRepository extends JpaRepository<UsageEvent, Long> {
    boolean existsByIdempotencyKey(String idempotencyKey);

    @Query("SELECT COALESCE(SUM(u.quantity), 0) FROM UsageEvent u WHERE u.subscriptionId = :subscriptionId")
    long sumQuantityBySubscriptionId(Long subscriptionId);
}