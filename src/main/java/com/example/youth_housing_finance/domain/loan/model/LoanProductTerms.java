package com.example.youth_housing_finance.domain.loan.model;

import java.time.LocalDate;
import java.util.List;

public record LoanProductTerms(
        String productId,
        List<LoanProductTermDetail> details,
        String cautionText,
        String officialUrl,
        LocalDate verifiedDate
) {

    public LoanProductTerms {
        details = details == null
                ? List.of()
                : List.copyOf(details);
    }
}
