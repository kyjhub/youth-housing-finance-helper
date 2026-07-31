package com.example.youth_housing_finance.domain.loan.calculation;

import java.util.List;

public record LoanInterestEstimate(
        String productId,
        List<LoanAllocationEstimate> allocationOptions,
        List<String> reviewReasons,
        List<String> assumptions
) {

    public LoanInterestEstimate {
        allocationOptions = allocationOptions == null
                ? List.of()
                : List.copyOf(allocationOptions);
        reviewReasons = reviewReasons == null
                ? List.of()
                : List.copyOf(reviewReasons);
        assumptions = assumptions == null
                ? List.of()
                : List.copyOf(assumptions);
    }

    public boolean requiresInstitutionReview() {
        return !reviewReasons.isEmpty();
    }
}
