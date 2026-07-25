package com.example.youth_housing_finance.domain.model;

import java.math.BigDecimal;

public record YouthPolicyEligibility(
        Integer minimumAge,
        Integer maximumAge,
        BigDecimal minimumAnnualIncome,
        BigDecimal maximumAnnualIncome,
        String additionalConditions,
        String exclusionConditions
) {
}
