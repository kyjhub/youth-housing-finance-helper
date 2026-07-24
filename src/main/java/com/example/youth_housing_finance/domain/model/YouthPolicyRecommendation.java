package com.example.youth_housing_finance.domain.model;

public record YouthPolicyRecommendation(
        String policyId,
        String name,
        String description,
        String supportDetails,
        YouthPolicyEligibility eligibility,
        YouthPolicyApplication application,
        String providerName
) {
}
