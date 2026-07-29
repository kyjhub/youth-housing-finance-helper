package com.example.youth_housing_finance.domain.loan.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Set;

public record LoanApplicantProfile(
        Long id,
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
        List<OwnedHome> ownedHomes,
        Boolean hasExistingLoan,
        Set<ExistingLoanType> existingLoanTypes

) {

    public LoanApplicantProfile {
        ownedHomes = ownedHomes == null
                ? null
                : List.copyOf(ownedHomes);
        existingLoanTypes = existingLoanTypes == null
                ? Set.of()
                : Set.copyOf(existingLoanTypes);
    }

    public int ageAt(LocalDate evaluationDate) {
        return Period.between(birthDate, evaluationDate).getYears();
    }
}
