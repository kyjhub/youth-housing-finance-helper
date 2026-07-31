package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanComponentType;

import java.math.BigDecimal;

public record LoanComponentEstimate(
        LoanComponentType componentType,
        BigDecimal estimatedLoanAmount,
        BigDecimal minimumInterestRate,
        BigDecimal maximumInterestRate,
        BigDecimal minimumMonthlyInterest,
        BigDecimal maximumMonthlyInterest
) {
}
