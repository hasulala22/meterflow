package com.meterflow.catalogue;

import com.meterflow.shared.Money;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

public class StandardChargeStrategies {

    @Component
    public static class FlatFeeStrategy implements ChargeStrategy {
        @Override
        public ChargeType supportedType() { return ChargeType.FLAT_FEE; }

        @Override
        public Money calculate(Plan plan, long billableUnits) {
            return new Money(plan.getUnitPrice(), plan.getCurrency());
        }
    }

    @Component
    public static class PerUnitStrategy implements ChargeStrategy {
        @Override
        public ChargeType supportedType() { return ChargeType.PER_UNIT; }

        @Override
        public Money calculate(Plan plan, long billableUnits) {
            BigDecimal total = plan.getUnitPrice().multiply(BigDecimal.valueOf(billableUnits));
            return new Money(total, plan.getCurrency());
        }
    }

    @Component
    public static class PackageStrategy implements ChargeStrategy {
        @Override
        public ChargeType supportedType() { return ChargeType.PACKAGE; }

        @Override
        public Money calculate(Plan plan, long billableUnits) {
            if (billableUnits <= 0) return Money.zero(plan.getCurrency());
            long pkgSize = Math.max(1, plan.getPackageSize());
            long packages = (long) Math.ceil((double) billableUnits / pkgSize);
            BigDecimal total = plan.getUnitPrice().multiply(BigDecimal.valueOf(packages));
            return new Money(total, plan.getCurrency());
        }
    }

    @Component
    public static class GraduatedTierStrategy implements ChargeStrategy {
        @Override
        public ChargeType supportedType() { return ChargeType.GRADUATED_TIER; }

        @Override
        public Money calculate(Plan plan, long billableUnits) {
            if (billableUnits <= 0) return Money.zero(plan.getCurrency());
            long firstTierUnits = Math.min(billableUnits, plan.getTierThreshold());
            long secondTierUnits = Math.max(0, billableUnits - plan.getTierThreshold());

            BigDecimal firstCost = plan.getUnitPrice().multiply(BigDecimal.valueOf(firstTierUnits));
            BigDecimal secondCost = plan.getTierUnitPrice().multiply(BigDecimal.valueOf(secondTierUnits));
            return new Money(firstCost.add(secondCost), plan.getCurrency());
        }
    }

    @Component
    public static class VolumeTierStrategy implements ChargeStrategy {
        @Override
        public ChargeType supportedType() { return ChargeType.VOLUME_TIER; }

        @Override
        public Money calculate(Plan plan, long billableUnits) {
            if (billableUnits <= 0) return Money.zero(plan.getCurrency());
            BigDecimal activeRate = billableUnits > plan.getTierThreshold()
                    ? plan.getTierUnitPrice()
                    : plan.getUnitPrice();
            return new Money(activeRate.multiply(BigDecimal.valueOf(billableUnits)), plan.getCurrency());
        }
    }

    @Component
    public static class PerSeatStrategy implements ChargeStrategy {
        @Override
        public ChargeType supportedType() { return ChargeType.PER_SEAT; }

        @Override
        public Money calculate(Plan plan, long billableUnits) {
            long seats = Math.max(1, billableUnits);
            return new Money(plan.getUnitPrice().multiply(BigDecimal.valueOf(seats)), plan.getCurrency());
        }
    }
}