package com.meterflow.catalogue;

import com.meterflow.shared.Money;

public interface ChargeStrategy {
    ChargeType supportedType();
    Money calculate(Plan plan, long billableUnits);
}