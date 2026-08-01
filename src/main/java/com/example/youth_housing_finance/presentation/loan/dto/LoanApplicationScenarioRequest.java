package com.example.youth_housing_finance.presentation.loan.dto;

import com.example.youth_housing_finance.domain.loan.model.LegalDongCode;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanContractType;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.example.youth_housing_finance.domain.loan.model.TargetHouseType;
import com.example.youth_housing_finance.domain.loan.model.UrbanAreaStatus;

import java.math.BigDecimal;

public record LoanApplicationScenarioRequest(
        LoanContractType contractType,
        LoanHousingType housingType,
        TargetHouseType targetHouseType,
        LegalDongCode desiredRegion,
        UrbanAreaStatus targetHouseUrbanAreaStatus,
        BigDecimal deposit,
        BigDecimal depositIncreaseAmount,
        BigDecimal monthlyRent,
        BigDecimal exclusiveArea,
        BigDecimal requestedLoanAmount
) {

    public LoanApplicationScenario toDomain() {
        return new LoanApplicationScenario(
                null,
                null,
                contractType,
                housingType,
                targetHouseType,
                desiredRegion,
                targetHouseUrbanAreaStatus,
                deposit,
                depositIncreaseAmount,
                monthlyRent,
                exclusiveArea,
                requestedLoanAmount,
                null);
    }
}
