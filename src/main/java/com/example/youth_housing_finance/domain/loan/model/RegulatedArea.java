package com.example.youth_housing_finance.domain.loan.model;

import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;

public record RegulatedArea(
        Long id,
        RegulationType regulationType,
        LawdCode lawdCode
) {
}
