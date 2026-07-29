package com.example.youth_housing_finance.domain.loan.eligibility;

import java.util.Map;

public record LoanEligibilityDecision(
        String productId,
        EvaluationScope scope,
        EvaluationStatus status,
        Map<String, EvaluationStatus> categoryResults,
        RuleEvaluationResult rootResult,
        String cautionText
) {

    public LoanEligibilityDecision {
        categoryResults = categoryResults == null
                ? Map.of()
                : Map.copyOf(categoryResults);
    }
}
