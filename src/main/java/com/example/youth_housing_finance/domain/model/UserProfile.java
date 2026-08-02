package com.example.youth_housing_finance.domain.model;

import java.math.BigDecimal;

/**
 * 청년정책 api용 도메인
 */
public record UserProfile(
        int age,
        BigDecimal annualIncome,
        BigDecimal cashAssets,
        String regionCode,
        HouseholdType householdType,
        HousingType desiredHousingType,
        MarriageStatus marriageStatus,
        EmploymentStatus employmentStatus,
        EducationLevel educationLevel,
        Major major
) {
}
