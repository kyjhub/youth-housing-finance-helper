package com.example.youth_housing_finance.domain.model;

public record SeedFinancialProductRecommendation(
        String productId,
        String name,
        String description,
        String eligibilitySummary,
        String applicationPeriod,
        String requiredDocuments,
        String providerName
) {
}
