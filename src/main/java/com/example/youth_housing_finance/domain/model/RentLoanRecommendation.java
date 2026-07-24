package com.example.youth_housing_finance.domain.model;

import java.util.List;

public record RentLoanRecommendation(
        String productId,
        String financialCompanyName,
        String productName,
        String joinWay,
        String loanLimit,
        String additionalCosts,
        String earlyRepaymentFee,
        String delinquencyRate,
        String eligibilityText,
        List<RentLoanOption> options
) {
    public RentLoanRecommendation {
        options = List.copyOf(options);
    }
}
