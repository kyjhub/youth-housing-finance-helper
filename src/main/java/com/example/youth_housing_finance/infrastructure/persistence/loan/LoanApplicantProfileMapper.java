package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;

import java.util.Objects;

public final class LoanApplicantProfileMapper {

    private LoanApplicantProfileMapper() {
    }

    public static LoanApplicantProfile toDomain(ApplicantProfileEntity entity) {
        Objects.requireNonNull(entity, "대출 신청자 엔티티는 null일 수 없습니다");

        return new LoanApplicantProfile(
                entity.getId(),
                entity.getBirthDate(),
                entity.getMaritalStatus(),
                entity.getMarriageDurationMonths(),
                entity.getHouseholdRole(),
                entity.getSingleHouseholdHead(),
                entity.getAllHouseholdMembersHomeless(),
                entity.getAnnualIncome(),
                entity.getDualIncomeHousehold(),
                entity.getEmploymentStatus(),
                entity.getEmploymentDurationMonths(),
                entity.getTotalAsset(),
                entity.getNetAsset(),
                entity.getChildCount(),
                entity.getYoungestChildBirthDate(),
                entity.getOwnedHomes().stream()
                        .map(OwnedHomeMapper::toDomain)
                        .toList(),
                entity.getHasExistingLoan(),
                entity.getExistingLoanTypes()
        );
    }
}
