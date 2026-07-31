package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LegalDongCode;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;

import java.util.Objects;

public final class LoanApplicationScenarioMapper {

    private LoanApplicationScenarioMapper() {
    }

    public static LoanApplicationScenario toDomain(LoanApplicationScenarioEntity entity) {
        Objects.requireNonNull(entity, "대출 신청 시나리오 엔티티는 null일 수 없습니다");

        return new LoanApplicationScenario(
                entity.getId(),
                entity.getApplicantProfile().getId(),
                entity.getContractType(),
                entity.getHousingType(),
                entity.getTargetHouseType(),
                entity.getReferenceTransactionId(),
                new LegalDongCode(
                        entity.getDesiredRegion().getCode(),
                        entity.getDesiredRegion().getName()),
                entity.getTargetHouseUrbanAreaStatus(),
                entity.getDeposit(),
                entity.getDepositIncreaseAmount(),
                entity.getMonthlyRent(),
                entity.getMaintenanceFee(),
                entity.getExclusiveArea(),
                entity.getRequestedLoanAmount(),
                entity.getCreatedAt()
        );
    }
}
