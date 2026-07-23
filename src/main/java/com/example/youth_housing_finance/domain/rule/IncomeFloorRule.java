package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.UserProfile;

import java.math.BigDecimal;

public class IncomeFloorRule implements EligibilityRule {

    private final BigDecimal minAnnualIncome;

    public IncomeFloorRule(BigDecimal minAnnualIncome) {
        this.minAnnualIncome = minAnnualIncome;
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return profile.annualIncome().compareTo(minAnnualIncome) >= 0;
    }
}
