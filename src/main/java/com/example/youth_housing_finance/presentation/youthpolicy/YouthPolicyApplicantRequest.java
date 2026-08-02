package com.example.youth_housing_finance.presentation.youthpolicy;

import com.example.youth_housing_finance.domain.model.EducationLevel;
import com.example.youth_housing_finance.domain.model.EmploymentStatus;
import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.example.youth_housing_finance.domain.model.Major;
import com.example.youth_housing_finance.domain.model.MarriageStatus;
import com.example.youth_housing_finance.domain.model.UserProfile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;

public record YouthPolicyApplicantRequest(
        LocalDate birthDate,
        BigDecimal annualIncome,
        String regionCode,
        MarriageStatus marriageStatus,
        EmploymentStatus employmentStatus,
        EducationLevel educationLevel,
        Major major
) {

    public UserProfile toDomain(Clock clock) {
        LocalDate today = LocalDate.now(clock);
        if (birthDate == null || birthDate.isAfter(today)) {
            throw badRequest("생년월일을 올바르게 입력해 주세요.");
        }
        if (annualIncome == null || annualIncome.signum() < 0) {
            throw badRequest("연소득은 0원 이상이어야 합니다.");
        }
        if (regionCode == null || !regionCode.matches("\\d{5}")) {
            throw badRequest("거주지역을 선택해 주세요.");
        }
        if (marriageStatus == null || employmentStatus == null
                || educationLevel == null || major == null) {
            throw badRequest("필수 선택 항목을 모두 입력해 주세요.");
        }

        return new UserProfile(
                Period.between(birthDate, today).getYears(),
                annualIncome,
                BigDecimal.ZERO,
                regionCode,
                HouseholdType.SINGLE,
                HousingType.WOLSE,
                marriageStatus,
                employmentStatus,
                educationLevel,
                major
        );
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
