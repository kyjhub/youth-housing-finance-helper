package com.example.youth_housing_finance.domain.model;

import java.math.BigDecimal;

public record RentLoanOption(
        String repaymentTypeName,
        String rateTypeName,
        BigDecimal minimumRate,
        BigDecimal maximumRate,
        BigDecimal averageRate
) {
}
