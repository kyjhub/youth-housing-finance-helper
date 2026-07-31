package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.calculation.LoanProductCalculationPolicy;

import java.util.Objects;

public final class LoanProductCalculationPolicyMapper {

    private LoanProductCalculationPolicyMapper() {
    }

    public static LoanProductCalculationPolicy toDomain(
            LoanProductCalculationPolicyEntity entity
    ) {
        Objects.requireNonNull(
                entity,
                "대출상품 계산 정책 엔티티는 null일 수 없습니다");

        return new LoanProductCalculationPolicy(
                entity.getProduct().getId(),
                entity.getCalculationType(),
                entity.getParameters()
        );
    }
}
