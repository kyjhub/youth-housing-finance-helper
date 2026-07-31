package com.example.youth_housing_finance.domain.loan.model;

import java.math.BigDecimal;

public record LoanProductTermDetail(
        LoanComponentType componentType,
        BigDecimal minimumInterestRate,
        BigDecimal maximumInterestRate,
        Long advertisedMaximumLoanAmount,
        String interestRateSummary,
        String loanLimitSummary
) {
}
