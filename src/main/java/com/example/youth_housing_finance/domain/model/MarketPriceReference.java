package com.example.youth_housing_finance.domain.model;

import java.math.BigDecimal;
import java.time.YearMonth;

public record MarketPriceReference(
        String region,
        BuildingType buildingType,
        HousingType housingType,
        YearMonth yearMonth,
        BigDecimal medianDeposit,
        BigDecimal medianMonthlyRent
) {
}
