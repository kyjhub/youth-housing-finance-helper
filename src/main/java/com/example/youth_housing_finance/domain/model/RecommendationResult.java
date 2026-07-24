package com.example.youth_housing_finance.domain.model;

import java.util.List;

public record RecommendationResult(
        List<YouthPolicyRecommendation> youthPolicies,
        List<RentLoanRecommendation> rentLoans,
        List<SeedFinancialProductRecommendation> seedFinancialProducts
) {
    public RecommendationResult {
        youthPolicies = List.copyOf(youthPolicies);
        rentLoans = List.copyOf(rentLoans);
        seedFinancialProducts = List.copyOf(seedFinancialProducts);
    }
}
