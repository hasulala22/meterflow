package com.meterflow.catalogue;

import com.meterflow.shared.Money;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "plans")
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private int version = 1;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChargeType chargeType;

    @Column(nullable = false)
    private String aggregationType = "SUM"; // SUM, COUNT, MAX, UNIQUE, LATEST

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Money.Currency currency = Money.Currency.BDT;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal tierUnitPrice = BigDecimal.ZERO;

    private long tierThreshold = 5000;
    private long freeAllowance = 0;
    private long packageSize = 1000;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal minimumCommitment = BigDecimal.ZERO;

    public Plan() {}

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public ChargeType getChargeType() { return chargeType; }
    public void setChargeType(ChargeType chargeType) { this.chargeType = chargeType; }
    public String getAggregationType() { return aggregationType; }
    public void setAggregationType(String aggregationType) { this.aggregationType = aggregationType; }
    public Money.Currency getCurrency() { return currency; }
    public void setCurrency(Money.Currency currency) { this.currency = currency; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getTierUnitPrice() { return tierUnitPrice; }
    public void setTierUnitPrice(BigDecimal tierUnitPrice) { this.tierUnitPrice = tierUnitPrice; }
    public long getTierThreshold() { return tierThreshold; }
    public void setTierThreshold(long tierThreshold) { this.tierThreshold = tierThreshold; }
    public long getFreeAllowance() { return freeAllowance; }
    public void setFreeAllowance(long freeAllowance) { this.freeAllowance = freeAllowance; }
    public long getPackageSize() { return packageSize; }
    public void setPackageSize(long packageSize) { this.packageSize = packageSize; }
    public BigDecimal getMinimumCommitment() { return minimumCommitment; }
    public void setMinimumCommitment(BigDecimal minimumCommitment) { this.minimumCommitment = minimumCommitment; }
}