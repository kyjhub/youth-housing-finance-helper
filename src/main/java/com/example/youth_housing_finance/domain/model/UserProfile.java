package com.example.youth_housing_finance.domain.model;

import java.math.BigDecimal;

public record UserProfile(
        int age,
        BigDecimal annualIncome,
        BigDecimal cashAssets,
        String region,
        HouseholdType householdType,
        HousingType desiredHousingType,
        MarriageStatus marriageStatus,
        EmploymentStatus employmentStatus,
        EducationLevel educationLevel,
        Major major
) {
}
