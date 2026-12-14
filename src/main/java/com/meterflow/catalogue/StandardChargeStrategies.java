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
}