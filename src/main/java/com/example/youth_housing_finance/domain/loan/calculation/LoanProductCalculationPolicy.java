package com.example.youth_housing_finance.domain.loan.calculation;

import com.fasterxml.jackson.databind.JsonNode;

public record LoanProductCalculationPolicy(
        String productId,
        LoanCalculationType calculationType,
        JsonNode parameters
) {
}
