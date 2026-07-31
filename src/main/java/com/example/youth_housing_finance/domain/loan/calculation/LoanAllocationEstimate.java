package com.example.youth_housing_finance.domain.loan.calculation;

import java.math.BigDecimal;
import java.util.List;

public record LoanAllocationEstimate(
        LoanAllocationPriority priority,        // 보증금, 월세 중 우선순위
        List<LoanComponentEstimate> components,
        BigDecimal totalEstimatedLoanAmount,
        BigDecimal minimumMonthlyInterest,
        BigDecimal maximumMonthlyInterest
) {

    public LoanAllocationEstimate {
        components = components == null
                ? List.of()
                : List.copyOf(components);
    }
}
