package com.example.youth_housing_finance.domain.loan.eligibility;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public record RuleEvaluationResult(
        EvaluationStatus status,
        String nodeType,
        String category,
        String field,
        String operator,
        String actualValue,
        JsonNode expectedValue,
        List<RuleEvaluationResult> children
) {

    public RuleEvaluationResult {
        children = children == null ? List.of() : List.copyOf(children);
    }
}
