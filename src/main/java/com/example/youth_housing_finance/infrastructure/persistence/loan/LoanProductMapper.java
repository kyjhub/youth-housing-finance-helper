package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanProduct;

import java.util.Objects;

public final class LoanProductMapper {

    private LoanProductMapper() {
    }

    public static LoanProduct toDomain(
            LoanProductEntity entity
    ) {
        Objects.requireNonNull(
                entity,
                "주택도시기금 대출상품 엔티티는 null일 수 없습니다");

        return new LoanProduct(
                entity.getId(),
                entity.getName(),
                entity.getSource(),
                entity.getProviderName(),
                entity.getHandlingInstitutionNames()
        );
    }
}
