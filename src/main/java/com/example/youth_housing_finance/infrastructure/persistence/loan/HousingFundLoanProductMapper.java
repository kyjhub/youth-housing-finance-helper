package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.HousingFundLoanProduct;

import java.util.Objects;

public final class HousingFundLoanProductMapper {

    private HousingFundLoanProductMapper() {
    }

    public static HousingFundLoanProduct toDomain(
            HousingFundLoanProductEntity entity
    ) {
        Objects.requireNonNull(
                entity,
                "주택도시기금 대출상품 엔티티는 null일 수 없습니다");

        return new HousingFundLoanProduct(
                entity.getId(),
                entity.getName(),
                entity.getProviderName(),
                entity.getHandlingInstitutionNames()
        );
    }
}
