package com.example.youth_housing_finance.domain.loan.eligibility;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;

import java.time.LocalDate;

/**
 * 규칙 언어가 지원하는 필드 하나의 정의.
 *
 * <p>{@code resolver}는 평가기가 실제 값을 꺼낼 때 쓰고, 나머지 메타데이터는
 * seed 규칙을 적재 시점에 검증할 때 쓴다. 허용 연산자는 {@link FieldValueType}에서
 * 파생되므로 별도 필드로 두지 않는다.</p>
 */
public record EligibilityFieldDefinition(
        String field,
        FieldValueType valueType,
        Class<? extends Enum<?>> enumType,
        FieldScope scope,
        FieldResolver resolver
) {

    @FunctionalInterface
    public interface FieldResolver {
        Object resolve(
                LoanApplicantProfile applicant,
                LoanApplicationScenario scenario,
                LocalDate applicationDate);
    }
}
