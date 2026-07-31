package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTerms;

public interface LoanEstimateCalculator {

    boolean supports(LoanCalculationType calculationType);

    LoanInterestEstimate calculate(
            LoanApplicationScenario scenario,
            LoanProductTerms terms,
            LoanProductCalculationPolicy policy);
}
