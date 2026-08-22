package com.example.youth_housing_finance.domain.loan.authoring;

import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public record EligibilityRuleDraft(
        Long id,
        String productId,
        String sourceUrl,
        String aiModel,
        JsonNode aiRawResponse,
        DraftStatus status,
        JsonNode ruleDefinition,
        Set<LoanHousingType> supportedHousingTypes,
        String cautionText,
        List<UnsupportedCondition> unsupportedConditions,
        List<String> validationErrors,
        Instant createdAt,
        Instant updatedAt,
        Instant approvedAt,
        String approvedBy,
        String publishedRuleSetId,
        Integer publishedVersion
) {

    public EligibilityRuleDraft {
        supportedHousingTypes = supportedHousingTypes == null
                ? Set.of()
                : Set.copyOf(supportedHousingTypes);
        unsupportedConditions = unsupportedConditions == null
                ? List.of()
                : List.copyOf(unsupportedConditions);
        validationErrors = validationErrors == null
                ? List.of()
                : List.copyOf(validationErrors);
    }
}
