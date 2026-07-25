package com.example.youth_housing_finance.domain.model;

import java.util.List;

public record YouthPolicyRecommendation(
        String policyId,
        String name,
        String category,
        String description,
        String supportDetails,
        YouthPolicyEligibility eligibility,
        YouthPolicySupportScale supportScale,
        YouthPolicyBusinessPeriod businessPeriod,
        YouthPolicyApplication application,
        List<String> referenceUrls,
        String etcNote,
        String providerName
) {
    public YouthPolicyRecommendation {
        referenceUrls = List.copyOf(referenceUrls);
    }
}
