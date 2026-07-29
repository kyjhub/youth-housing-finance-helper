package com.example.youth_housing_finance.domain.loan.model;

import java.util.List;

public record LoanProduct(
        String id,
        String name,
        LoanProductSource source,
        String providerName,
        List<String> handlingInstitutionNames
) {

    public LoanProduct {
        handlingInstitutionNames = handlingInstitutionNames == null
                ? List.of()
                : List.copyOf(handlingInstitutionNames);
    }
}
