package com.example.youth_housing_finance.domain.loan.calculation;

public interface LoanEstimateCalculator {

    boolean supports(LoanCalculationType calculationType);

    LoanInterestEstimate calculate(LoanCalculationContext context);
}
