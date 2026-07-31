package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTerms;

import java.time.LocalDate;

public record LoanCalculationContext(
        LoanApplicantProfile applicantProfile,
        LoanApplicationScenario applicationScenario,
        LoanProductTerms productTerms,
        LoanProductCalculationPolicy calculationPolicy,
        LocalDate applicationDate
) {
}
