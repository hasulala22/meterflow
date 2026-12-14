package com.meterflow.metering;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "usage_events")
public class UsageEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String idempotencyKey;

    @Column(nullable = false)
    private Long subscriptionId;

    @Column(nullable = false)
    private String metricName;

    @Column(nullable = false)
    private long quantity;

    private String distinctKey;

    @Column(nullable = false)
    private Instant eventTimestamp = Instant.now();

    @Column(nullable = false)
    private Instant recordedAt = Instant.now();

    @Column(nullable = false)
    private boolean lateAdjustment = false;

    public UsageEvent() {}

    public UsageEvent(String idempotencyKey, Long subscriptionId, String metricName, long quantity) {
        this(idempotencyKey, subscriptionId, metricName, quantity, null, Instant.now());
    }

    public UsageEvent(String idempotencyKey, Long subscriptionId, String metricName,
                      long quantity, String distinctKey, Instant eventTimestamp) {
        this.idempotencyKey = idempotencyKey;
        this.subscriptionId = subscriptionId;
        this.metricName = metricName;
        this.quantity = quantity;
        this.distinctKey = distinctKey;
        this.eventTimestamp = eventTimestamp != null ? eventTimestamp : Instant.now();
        this.recordedAt = Instant.now();

        long hoursLate = Duration.between(this.eventTimestamp, this.recordedAt).toHours();
        if (hoursLate > 72) {
            throw new IllegalArgumentException("Event rejected: exceeds 72-hour late arrival window (" + hoursLate + "h late)");
        }
        this.lateAdjustment = hoursLate >= 1;
    }

    public Long getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Long getSubscriptionId() { return subscriptionId; }
    public String getMetricName() { return metricName; }
    public long getQuantity() { return quantity; }
    public String getDistinctKey() { return distinctKey; }
    public Instant getEventTimestamp() { return eventTimestamp; }
    public Instant getRecordedAt() { return recordedAt; }
    public boolean isLateAdjustment() { return lateAdjustment; }
}