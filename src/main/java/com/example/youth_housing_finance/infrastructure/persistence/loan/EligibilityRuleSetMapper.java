package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.EligibilityRuleSet;

import java.util.Objects;

public final class EligibilityRuleSetMapper {

    private EligibilityRuleSetMapper() {
    }

    public static EligibilityRuleSet toDomain(EligibilityRuleSetEntity entity) {
        Objects.requireNonNull(entity, "대출 자격요건 규칙 엔티티는 null일 수 없습니다");

        return new EligibilityRuleSet(
                entity.getId(),
                entity.getProduct().getId(),
                entity.getVersion(),
                entity.getSupportedHousingTypes(),
                entity.getRuleDefinition(),
                entity.getCautionText()
        );
    }
}
