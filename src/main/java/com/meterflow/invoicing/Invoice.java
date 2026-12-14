package com.meterflow.invoicing;

import com.meterflow.shared.Money;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "invoices")
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long subscriptionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvoiceStatus status = InvoiceStatus.DRAFT;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "amount", column = @Column(name = "total_amount")),
        @AttributeOverride(name = "currency", column = @Column(name = "currency"))
    })
    private Money total = Money.zero(Money.Currency.BDT);

    @Column(nullable = false)
    private Instant issuedAt = Instant.now();

    public Invoice() {}

    public void issue() {
        if (this.status != InvoiceStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT invoices can be issued");
        }
        this.status = InvoiceStatus.ISSUED;
        this.issuedAt = Instant.now();
    }

    public void markPaid() {
        if (this.status != InvoiceStatus.ISSUED) {
            throw new IllegalStateException("Only ISSUED invoices can be marked PAID");
        }
        this.status = InvoiceStatus.PAID;
    }

    public void voidInvoice() {
        if (this.status == InvoiceStatus.PAID) {
            throw new IllegalStateException("Cannot void a PAID invoice");
        }
        this.status = InvoiceStatus.VOID;
    }

    public Long getId() { return id; }
    public Long getSubscriptionId() { return subscriptionId; }
    public void setSubscriptionId(Long subscriptionId) { this.subscriptionId = subscriptionId; }
    public InvoiceStatus getStatus() { return status; }
    public void setStatus(InvoiceStatus status) { this.status = status; }
    public Money getTotal() { return total; }
    public void setTotal(Money total) { this.total = total; }
    public Instant getIssuedAt() { return issuedAt; }
    public void setIssuedAt(Instant issuedAt) { this.issuedAt = issuedAt; }
}