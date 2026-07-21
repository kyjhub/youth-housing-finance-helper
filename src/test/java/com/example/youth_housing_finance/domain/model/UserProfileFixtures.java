package com.example.youth_housing_finance.domain.model;

import java.math.BigDecimal;

public final class UserProfileFixtures {

    private UserProfileFixtures() {
    }

    public static UserProfile of(int age, long annualIncome, long cashAssets, String region, HouseholdType householdType) {
        return new UserProfile(age, BigDecimal.valueOf(annualIncome), BigDecimal.valueOf(cashAssets), region,
                householdType, HousingType.JEONSE);
    }
}
