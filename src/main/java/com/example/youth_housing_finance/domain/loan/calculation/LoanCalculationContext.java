package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;

import java.time.LocalDate;

public record LoanCalculationContext(
        LoanApplicantProfile applicantProfile,
        LoanApplicationScenario applicationScenario,
        LoanProductCalculationPolicy calculationPolicy,
        LocalDate applicationDate
) {
}
