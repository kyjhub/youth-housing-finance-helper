package com.example.youth_housing_finance.domain.loan.calculation;

import java.math.BigDecimal;
import java.util.List;

public record LoanInterestEstimate(
        String productId,
        BigDecimal referenceLowerLoanLimit,
        BigDecimal estimatedUpperLoanLimit,
        BigDecimal estimatedLoanAmount,
        List<LoanAllocationEstimate> allocationOptions,
        List<LoanRateOptionEstimate> rateOptions,
        List<String> reviewReasons,
        List<String> assumptions
) {

    public LoanInterestEstimate {
        allocationOptions = allocationOptions == null
                ? List.of()
                : List.copyOf(allocationOptions);
        rateOptions = rateOptions == null
                ? List.of()
                : List.copyOf(rateOptions);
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

    public LoanInterestEstimate(
            String productId,
            List<LoanAllocationEstimate> allocationOptions,
            List<String> reviewReasons,
            List<String> assumptions
    ) {
        this(
                productId,
                null,
                null,
                null,
                allocationOptions,
                List.of(),
                reviewReasons,
                assumptions);
    }
}
