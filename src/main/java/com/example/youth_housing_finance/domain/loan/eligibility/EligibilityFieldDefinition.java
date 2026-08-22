package com.example.youth_housing_finance.domain.loan.eligibility;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;

import java.time.LocalDate;
import java.util.Set;

public record EligibilityFieldDefinition(
        String field,
        FieldValueType valueType,
        Class<? extends Enum<?>> enumType,
        Set<String> allowedOperators,
        FieldScope scope,
        FieldResolver resolver
) {

    public EligibilityFieldDefinition {
        allowedOperators = Set.copyOf(allowedOperators);
    }

    @FunctionalInterface
    public interface FieldResolver {
        Object resolve(
                LoanApplicantProfile applicant,
                LoanApplicationScenario scenario,
                LocalDate applicationDate);
    }
}
