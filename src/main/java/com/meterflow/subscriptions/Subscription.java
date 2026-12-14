package com.meterflow.subscriptions;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "subscriptions")
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false)
    private Long planId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionStatus status = SubscriptionStatus.TRIAL;

    private int seats = 1;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal monthlyBudget = new BigDecimal("5000.0000");

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal prorationCredit = BigDecimal.ZERO;

    @Column(nullable = false)
    private Instant periodStart = Instant.now();

    @Column(nullable = false)
    private Instant periodEnd = Instant.now().plus(30, ChronoUnit.DAYS);

    public Subscription() {}

    public Subscription(String customerId, Long planId) {
        this.customerId = customerId;
        this.planId = planId;
    }

    public void activate() {
        if (this.status == SubscriptionStatus.CANCELLED) {
            throw new IllegalStateException("Cancelled subscription cannot be reactivated");
        }
        this.status = SubscriptionStatus.ACTIVE;
    }

    public void pause() {
        if (this.status != SubscriptionStatus.ACTIVE) {
            throw new IllegalStateException("Only ACTIVE subscriptions can be paused");
        }
        this.status = SubscriptionStatus.PAUSED;
    }

    public void markPastDue() {
        if (this.status == SubscriptionStatus.ACTIVE) {
            this.status = SubscriptionStatus.PAST_DUE;
        }
    }

    public void cancel() {
        this.status = SubscriptionStatus.CANCELLED;
    }

    public BigDecimal changePlanWithProration(Long newPlanId, BigDecimal oldPlanRate, BigDecimal newPlanRate) {
        if (this.status != SubscriptionStatus.ACTIVE && this.status != SubscriptionStatus.TRIAL) {
            throw new IllegalStateException("Plan can only be changed for ACTIVE or TRIAL subscriptions");
        }
        long totalDays = Math.max(1, ChronoUnit.DAYS.between(periodStart, periodEnd));
        long remainingDays = Math.max(0, ChronoUnit.DAYS.between(Instant.now(), periodEnd));
        BigDecimal ratio = BigDecimal.valueOf(remainingDays)
                .divide(BigDecimal.valueOf(totalDays), 4, RoundingMode.HALF_UP);

        BigDecimal unusedOldCredit = oldPlanRate.multiply(ratio).setScale(4, RoundingMode.HALF_UP);
        BigDecimal proratedNewCharge = newPlanRate.multiply(ratio).setScale(4, RoundingMode.HALF_UP);
        BigDecimal netAdjustment = proratedNewCharge.subtract(unusedOldCredit);

        if (netAdjustment.compareTo(BigDecimal.ZERO) < 0) {
            this.prorationCredit = this.prorationCredit.add(netAdjustment.abs());
        }
        this.planId = newPlanId;
        return netAdjustment;
    }

    public Long getId() { return id; }
    public String getCustomerId() { return customerId; }
    public Long getPlanId() { return planId; }
    public int getSeats() { return seats; }
    public void setSeats(int seats) { this.seats = Math.max(1, seats); }
    public BigDecimal getMonthlyBudget() { return monthlyBudget; }
    public void setMonthlyBudget(BigDecimal monthlyBudget) { this.monthlyBudget = monthlyBudget; }
    public BigDecimal getProrationCredit() { return prorationCredit; }
    public SubscriptionStatus getStatus() { return status; }
    public Instant getPeriodStart() { return periodStart; }
    public Instant getPeriodEnd() { return periodEnd; }
}