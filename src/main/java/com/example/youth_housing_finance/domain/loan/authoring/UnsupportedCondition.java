package com.example.youth_housing_finance.domain.loan.authoring;

public record UnsupportedCondition(
        String sourceText,
        String reason,
        String reviewType
) {
}
