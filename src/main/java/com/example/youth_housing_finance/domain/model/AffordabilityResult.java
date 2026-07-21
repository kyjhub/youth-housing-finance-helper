package com.example.youth_housing_finance.domain.model;

import java.math.BigDecimal;

public record AffordabilityResult(
        BigDecimal monthlyHousingCost,
        BigDecimal rentToIncomeRatio,
        boolean affordable,
        boolean aboveMarketAverage
) {
}
