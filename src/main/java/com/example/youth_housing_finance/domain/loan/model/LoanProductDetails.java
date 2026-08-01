package com.example.youth_housing_finance.domain.loan.model;

public record LoanProductDetails(
        String productName,
        String loanTarget,
        String interestRate,
        String loanLimit,
        String loanPeriod
) {
}
