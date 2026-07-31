package com.example.youth_housing_finance.domain.loan.model;

import java.math.BigDecimal;
import java.time.Instant;

public record LoanApplicationScenario(
        Long id,
        Long applicantProfileId,
        LoanContractType contractType,
        LoanHousingType housingType,
        TargetHouseType targetHouseType,
        Long referenceTransactionId,
        LegalDongCode desiredRegion,
        UrbanAreaStatus targetHouseUrbanAreaStatus,
        BigDecimal deposit,
        BigDecimal depositIncreaseAmount,
        BigDecimal monthlyRent,
        BigDecimal maintenanceFee,
        BigDecimal exclusiveArea,
        BigDecimal requestedLoanAmount,
        Instant createdAt
) {
}
