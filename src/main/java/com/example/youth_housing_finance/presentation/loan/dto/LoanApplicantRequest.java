package com.example.youth_housing_finance.presentation.loan.dto;

import com.example.youth_housing_finance.domain.loan.model.ApplicantEmploymentStatus;
import com.example.youth_housing_finance.domain.loan.model.ApplicantMarriageStatus;
import com.example.youth_housing_finance.domain.loan.model.ExistingLoanType;
import com.example.youth_housing_finance.domain.loan.model.HouseholdRole;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.OwnedHome;
import com.example.youth_housing_finance.domain.loan.model.OwnedHomeType;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public record LoanApplicantRequest(
        LocalDate birthDate,
        ApplicantMarriageStatus maritalStatus,
        Integer marriageDurationMonths,
        HouseholdRole householdRole,
        Boolean singleHouseholdHead,
        Boolean allHouseholdMembersHomeless,
        BigDecimal annualIncome,
        Boolean dualIncomeHousehold,
        ApplicantEmploymentStatus employmentStatus,
        Integer employmentDurationMonths,
        BigDecimal totalAsset,
        BigDecimal netAsset,
        Integer childCount,
        LocalDate youngestChildBirthDate,
        List<OwnedHomeRequest> ownedHomes,
        Boolean hasExistingLoan,
        Set<ExistingLoanType> existingLoanTypes
) {

    public LoanApplicantProfile toDomain() {
        List<OwnedHome> homes = ownedHomes == null
                ? List.of()
                : ownedHomes.stream().map(OwnedHomeRequest::toDomain).toList();
        return new LoanApplicantProfile(
                null,
                birthDate,
                maritalStatus,
                marriageDurationMonths,
                householdRole,
                singleHouseholdHead,
                allHouseholdMembersHomeless,
                annualIncome,
                dualIncomeHousehold,
                employmentStatus,
                employmentDurationMonths,
                totalAsset,
                netAsset,
                childCount,
                youngestChildBirthDate,
                homes,
                hasExistingLoan,
                existingLoanTypes);
    }

    public record OwnedHomeRequest(
            OwnedHomeType homeType,
            BigDecimal price,
            LocalDate purchaseDate,
            String lawdCode
    ) {
        private OwnedHome toDomain() {
            LawdCode code = Arrays.stream(LawdCode.values())
                    .filter(candidate -> candidate.code().equals(lawdCode))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "지원하지 않는 보유주택 행정구역 코드입니다: " + lawdCode));
            return new OwnedHome(
                    null,
                    null,
                    code,
                    homeType,
                    price,
                    purchaseDate);
        }
    }
}
