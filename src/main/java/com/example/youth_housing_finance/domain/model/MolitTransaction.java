package com.example.youth_housing_finance.domain.model;

import java.math.BigDecimal;

public record MolitTransaction(
        BuildingType buildingType,
        String region,
        HousingType housingType,
        String dealYearMonth,
        BigDecimal deposit,
        BigDecimal monthlyRent,
        BigDecimal exclusiveArea
) {
}
