package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanProductTermDetail;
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
                entity.getDetails().stream()
                        .map(LoanProductTermsMapper::toDetail)
                        .toList(),
                entity.getCautionText(),
                entity.getOfficialUrl(),
                entity.getVerifiedDate()
        );
    }

    private static LoanProductTermDetail toDetail(
            LoanProductTermDetailEntity entity
    ) {
        return new LoanProductTermDetail(
                entity.getComponentType(),
                entity.getMinimumInterestRate(),
                entity.getMaximumInterestRate(),
                entity.getAdvertisedMaximumLoanAmount(),
                entity.getInterestRateSummary(),
                entity.getLoanLimitSummary()
        );
    }
}
