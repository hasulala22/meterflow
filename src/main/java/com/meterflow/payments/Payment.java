package com.meterflow.payments;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
@Entity
@Table(name = "payments")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String idempotencyKey;
    @Column(nullable = false)
    private Long invoiceId;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;
    private int retryCount = 0;
    private Instant nextRetryAt;
    private String failureReason;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();
    public Payment() {}
    public Payment(String idempotencyKey, Long invoiceId, BigDecimal amount) {
        this.idempotencyKey = idempotencyKey;
        this.invoiceId = invoiceId;
        this.amount = amount;
    }
    public void succeed() {
        this.status = PaymentStatus.SUCCEEDED;
        this.nextRetryAt = null;
        this.failureReason = null;
    }
    public void fail(String reason) {
        this.status = PaymentStatus.FAILED;
        this.failureReason = reason;
        scheduleNextRetry();
    }
    public void scheduleNextRetry() {
        this.retryCount++;
        long daysToAdd = switch (this.retryCount) {
            case 1 -> 1;
            case 2 -> 3;
            case 3 -> 7;
            default -> -1;
        };
        if (daysToAdd > 0) {
            this.nextRetryAt = Instant.now().plus(daysToAdd, ChronoUnit.DAYS);
        } else {
            this.nextRetryAt = null;
        }
    }
    public boolean attemptDunningRetry(boolean forceSuccess) {
        if (this.retryCount >= 3) {
            throw new IllegalStateException("Max dunning retry limit (3 attempts: Day 1, 3, 7) reached");
        }
        if (forceSuccess) {
            succeed();
            return true;
        }
        fail("Gateway retry declined on attempt #" + (this.retryCount + 1));
        return false;
    }
    public void refund() {
        if (this.status != PaymentStatus.SUCCEEDED) {
            throw new IllegalStateException("Only SUCCEEDED payments can be refunded");
        }
        this.status = PaymentStatus.REFUNDED;
    }
    public Long getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Long getInvoiceId() { return invoiceId; }
    public BigDecimal getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public int getRetryCount() { return retryCount; }
    public Instant getNextRetryAt() { return nextRetryAt; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
}
