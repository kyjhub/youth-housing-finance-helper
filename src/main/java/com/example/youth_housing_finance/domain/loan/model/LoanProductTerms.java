package com.example.youth_housing_finance.domain.loan.model;

public record LoanProductTerms(
        String productId,
        LoanProductDetails details,
        String cautionText,
        String officialUrl
) {
}
