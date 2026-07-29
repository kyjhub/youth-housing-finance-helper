package com.example.youth_housing_finance.domain.loan.model;

import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OwnedHome(
        Long id,
        Long applicantProfileId,
        LawdCode lawdCode,
        OwnedHomeType homeType,
        BigDecimal price,
        LocalDate purchaseDate
) {
}
