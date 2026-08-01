package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanProductDetails;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTerms;

import java.util.Objects;

public final class LoanProductTermsMapper {

    private LoanProductTermsMapper() {
    }

    public static LoanProductTerms toDomain(
            LoanProductTermsEntity entity
    ) {
        Objects.requireNonNull(
                entity,
                "대출상품 상세정보 엔티티는 null일 수 없습니다");

        return new LoanProductTerms(
                entity.getProduct().getId(),
                new LoanProductDetails(
                        entity.getProductName(),
                        entity.getLoanTarget(),
                        entity.getInterestRate(),
                        entity.getLoanLimit(),
                        entity.getLoanPeriod()),
                entity.getCautionText(),
                entity.getOfficialUrl()
        );
    }
}
