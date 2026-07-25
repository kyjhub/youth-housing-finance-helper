package com.example.youth_housing_finance.domain.model;

public record YouthPolicyApplication(
        String period,
        String method,
        String screeningMethod,
        String url,
        String requiredDocuments
) {
}
