package com.example.youth_housing_finance.domain.loan.eligibility;

import com.example.youth_housing_finance.domain.loan.model.EligibilityRuleSet;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;

import java.time.LocalDate;

public interface LoanEligibilityEvaluator {

    LoanEligibilityDecision evaluate(
            LoanApplicantProfile applicant,
            EligibilityRuleSet ruleSet,
            LocalDate applicationDate);

    LoanEligibilityDecision evaluate(
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario,
            EligibilityRuleSet ruleSet,
            LocalDate applicationDate);
}
