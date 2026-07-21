package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.UserProfile;

import java.math.BigDecimal;

public class IncomeCeilingRule implements EligibilityRule {

    private final BigDecimal maxAnnualIncome;

    public IncomeCeilingRule(BigDecimal maxAnnualIncome) {
        this.maxAnnualIncome = maxAnnualIncome;
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return profile.annualIncome().compareTo(maxAnnualIncome) <= 0;
    }
}
