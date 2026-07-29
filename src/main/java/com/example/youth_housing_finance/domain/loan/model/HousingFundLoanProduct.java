package com.example.youth_housing_finance.domain.loan.model;

import java.util.List;

public record HousingFundLoanProduct(
        String id,
        String name,
        String providerName,
        List<String> handlingInstitutionNames
) {

    public HousingFundLoanProduct {
        handlingInstitutionNames = handlingInstitutionNames == null
                ? List.of()
                : List.copyOf(handlingInstitutionNames);
    }
}
