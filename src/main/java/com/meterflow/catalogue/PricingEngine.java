package com.meterflow.catalogue;

import com.meterflow.shared.Money;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PricingEngine {

    private final Map<ChargeType, ChargeStrategy> strategies;

    public PricingEngine(List<ChargeStrategy> strategyList) {
        this.strategies = strategyList.stream()
                .collect(Collectors.toMap(ChargeStrategy::supportedType, Function.identity()));
    }

    public Money rateUsage(Plan plan, long totalUsage) {
        long billableUnits = Math.max(0, totalUsage - plan.getFreeAllowance());
        ChargeStrategy strategy = strategies.get(plan.getChargeType());
        if (strategy == null) {
            throw new IllegalArgumentException("Unsupported charge type: " + plan.getChargeType());
        }
        Money usageCost = strategy.calculate(plan, billableUnits);
        Money minCommit = new Money(plan.getMinimumCommitment(), plan.getCurrency());
        return usageCost.max(minCommit);
    }
}