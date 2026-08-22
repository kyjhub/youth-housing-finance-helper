package com.example.youth_housing_finance.domain.loan.authoring;

import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Set;

public record EligibilityRuleExtractionResult(
        String aiModel,
        JsonNode ruleDefinition,
        Set<LoanHousingType> supportedHousingTypes,
        String cautionText,
        List<UnsupportedCondition> unsupportedConditions,
        JsonNode rawResponse
) {

    public EligibilityRuleExtractionResult {
        supportedHousingTypes = supportedHousingTypes == null
                ? Set.of()
                : Set.copyOf(supportedHousingTypes);
        unsupportedConditions = unsupportedConditions == null
                ? List.of()
                : List.copyOf(unsupportedConditions);
    }
}
