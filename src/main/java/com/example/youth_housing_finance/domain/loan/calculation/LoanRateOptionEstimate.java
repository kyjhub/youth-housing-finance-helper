package com.example.youth_housing_finance.domain.loan.calculation;

import java.math.BigDecimal;

public record LoanRateOptionEstimate(
        String repaymentTypeCode,
        String repaymentTypeName,
        String interestRateTypeCode,
        String interestRateTypeName,
        BigDecimal minimumInterestRate,
        BigDecimal maximumInterestRate,
        BigDecimal averageInterestRate,
        boolean monthlyInterestCalculated,
        boolean interestRateMayChange,
        BigDecimal minimumMonthlyInterest,
        BigDecimal maximumMonthlyInterest
) {
}
