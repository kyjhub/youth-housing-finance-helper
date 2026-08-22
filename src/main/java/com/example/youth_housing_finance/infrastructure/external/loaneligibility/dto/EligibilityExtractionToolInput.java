package com.example.youth_housing_finance.infrastructure.external.loaneligibility.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EligibilityExtractionToolInput(
        JsonNode ruleDefinition,
        List<String> supportedHousingTypes,
        String cautionText,
        List<UnsupportedConditionInput> unsupportedConditions
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UnsupportedConditionInput(
            String sourceText,
            String reason,
            String reviewType
    ) {
    }
}
