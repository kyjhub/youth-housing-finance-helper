package com.example.youth_housing_finance.domain.loan.eligibility;

import java.util.Map;

public record LoanEligibilityDecision(
        String productId,
        EvaluationScope scope,      // 신청자 자격만 평가, 신청자/대상주택 모두 평가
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
