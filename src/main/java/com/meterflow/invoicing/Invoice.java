package com.meterflow.invoicing;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
@Entity
@Table(name = "invoices")
public class Invoice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String billingRunKey;
    @Column(nullable = false)
    private Long subscriptionId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvoiceStatus status = InvoiceStatus.DRAFT;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal subtotal = BigDecimal.ZERO;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal taxAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal creditApplied = BigDecimal.ZERO;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalAmount = BigDecimal.ZERO;
    @Column(length = 1000)
    private String lineItemSummary;
    @Column(nullable = false)
    private String currency = "BDT";
    @Column(nullable = false)
    private Instant createdAt = Instant.now();
    public Invoice() {}
    private Invoice(Builder b) {
        this.billingRunKey = b.billingRunKey;
        this.subscriptionId = b.subscriptionId;
        this.subtotal = b.subtotal;
        this.creditApplied = b.creditApplied;
        this.currency = b.currency;
        this.lineItemSummary = b.lineItemSummary;
        this.createdAt = Instant.now();
        applyVatTax(b.vatRate);
    }
    public void applyVatTax(BigDecimal vatRate) {
        BigDecimal taxable = subtotal.subtract(creditApplied).max(BigDecimal.ZERO);
        this.taxAmount = taxable.multiply(vatRate).setScale(4, RoundingMode.HALF_UP);
        this.totalAmount = taxable.add(this.taxAmount).setScale(4, RoundingMode.HALF_UP);
    }
    public void issue() {
        if (status != InvoiceStatus.DRAFT) throw new IllegalStateException("Only DRAFT invoices can be issued");
        status = InvoiceStatus.ISSUED;
    }
    public void markPaid() {
        if (status != InvoiceStatus.ISSUED) throw new IllegalStateException("Only ISSUED invoices can be marked PAID");
        status = InvoiceStatus.PAID;
    }
    public void voidInvoice() {
        if (status == InvoiceStatus.PAID) throw new IllegalStateException("PAID invoices cannot be voided");
        status = InvoiceStatus.VOID;
    }
    public void creditNote(BigDecimal creditAmount) {
        this.creditApplied = this.creditApplied.add(creditAmount);
        applyVatTax(new BigDecimal("0.15"));
        this.status = InvoiceStatus.VOID;
    }
    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private String billingRunKey;
        private Long subscriptionId;
        private BigDecimal subtotal = BigDecimal.ZERO;
        private BigDecimal creditApplied = BigDecimal.ZERO;
        private BigDecimal vatRate = new BigDecimal("0.15");
        private String currency = "BDT";
        private String lineItemSummary = "Usage charges";
        public Builder billingRunKey(String key) { this.billingRunKey = key; return this; }
        public Builder subscriptionId(Long id) { this.subscriptionId = id; return this; }
        public Builder subtotal(BigDecimal subtotal) { this.subtotal = subtotal; return this; }
        public Builder creditApplied(BigDecimal credit) { this.creditApplied = credit; return this; }
        public Builder vatRate(BigDecimal rate) { this.vatRate = rate; return this; }
        public Builder currency(String currency) { this.currency = currency; return this; }
        public Builder lineItemSummary(String summary) { this.lineItemSummary = summary; return this; }
        public Invoice build() { return new Invoice(this); }
    }
    public Long getId() { return id; }
    public String getBillingRunKey() { return billingRunKey; }
    public Long getSubscriptionId() { return subscriptionId; }
    public InvoiceStatus getStatus() { return status; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public BigDecimal getCreditApplied() { return creditApplied; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getLineItemSummary() { return lineItemSummary; }
    public String getCurrency() { return currency; }
    public Instant getCreatedAt() { return createdAt; }
}
