package com.example.youth_housing_finance.domain.model;

import java.math.BigDecimal;

public record DesiredHousing(
        HousingType housingType,
        BigDecimal deposit,
        BigDecimal monthlyRent
) {
}
