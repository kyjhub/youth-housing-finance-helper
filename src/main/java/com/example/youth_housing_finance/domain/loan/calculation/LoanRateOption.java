package com.example.youth_housing_finance.domain.loan.calculation;

import java.math.BigDecimal;

public record LoanRateOption(
        String repaymentTypeCode,
        String repaymentTypeName,
        String interestRateTypeCode,
        String interestRateTypeName,
        BigDecimal minimumInterestRate,
        BigDecimal maximumInterestRate,
        BigDecimal averageInterestRate
) {
}
