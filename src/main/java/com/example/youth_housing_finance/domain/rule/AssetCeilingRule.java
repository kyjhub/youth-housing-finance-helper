package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.UserProfile;

import java.math.BigDecimal;

public class AssetCeilingRule implements EligibilityRule {

    private final BigDecimal maxCashAssets;

    public AssetCeilingRule(BigDecimal maxCashAssets) {
        this.maxCashAssets = maxCashAssets;
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return profile.cashAssets().compareTo(maxCashAssets) <= 0;
    }
}
