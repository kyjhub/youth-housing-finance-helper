package com.example.youth_housing_finance.domain.loan.model;

import com.fasterxml.jackson.databind.JsonNode;

public record EligibilityRuleSet(
        String id,
        String productId,
        Integer version,
        JsonNode ruleDefinition,
        String cautionText
) {
}
