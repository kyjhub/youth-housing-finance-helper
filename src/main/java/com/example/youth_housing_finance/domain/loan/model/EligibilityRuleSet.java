package com.example.youth_housing_finance.domain.loan.model;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Set;

public record EligibilityRuleSet(
        String id,
        String productId,
        Integer version,
        Set<LoanHousingType> supportedHousingTypes,
        JsonNode ruleDefinition,
        String cautionText
) {

    public EligibilityRuleSet {
        supportedHousingTypes = supportedHousingTypes == null
                ? Set.of()
                : Set.copyOf(supportedHousingTypes);
    }
}
