package com.example.youth_housing_finance.presentation.youthpolicy;

import com.example.youth_housing_finance.domain.model.EducationLevel;
import com.example.youth_housing_finance.domain.model.EmploymentStatus;
import com.example.youth_housing_finance.domain.model.Major;
import com.example.youth_housing_finance.domain.model.MarriageStatus;
import com.example.youth_housing_finance.domain.rule.RegionRule;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class YouthPolicyApplicantRequestTest {

    private static final Clock KOREA_CLOCK = Clock.fixed(
            Instant.parse("2026-08-01T15:00:00Z"),
            ZoneId.of("Asia/Seoul"));

    @Test
    void 생년월일로_한국_기준_만_나이를_계산한다() {
        YouthPolicyApplicantRequest request = new YouthPolicyApplicantRequest(
                java.time.LocalDate.of(2000, 8, 3),
                new BigDecimal("32000000"),
                "11620",
                MarriageStatus.SINGLE,
                EmploymentStatus.EMPLOYED,
                EducationLevel.UNIVERSITY_GRADUATE,
                Major.ENGINEERING
        );

        var profile = request.toDomain(KOREA_CLOCK);

        assertThat(profile.age()).isEqualTo(25);
        assertThat(profile.regionCode()).isEqualTo("11620");
        assertThat(profile.educationLevel()).isEqualTo(EducationLevel.UNIVERSITY_GRADUATE);
    }

    @Test
    void 미래_생년월일은_거부한다() {
        YouthPolicyApplicantRequest request = new YouthPolicyApplicantRequest(
                java.time.LocalDate.of(2026, 8, 3),
                BigDecimal.ZERO,
                "11620",
                MarriageStatus.SINGLE,
                EmploymentStatus.UNEMPLOYED,
                EducationLevel.HIGH_SCHOOL_GRADUATE,
                Major.OTHER
        );

        assertThatThrownBy(() -> request.toDomain(KOREA_CLOCK))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("생년월일");
    }

    @Test
    void 지역은_5자리_법정_시군구_코드로_정확히_비교한다() {
        YouthPolicyApplicantRequest request = new YouthPolicyApplicantRequest(
                java.time.LocalDate.of(2000, 1, 1),
                BigDecimal.ZERO,
                "11620",
                MarriageStatus.SINGLE,
                EmploymentStatus.UNEMPLOYED,
                EducationLevel.UNIVERSITY_GRADUATE,
                Major.OTHER
        );
        var profile = request.toDomain(KOREA_CLOCK);

        assertThat(new RegionRule("11620").isSatisfiedBy(profile)).isTrue();
        assertThat(new RegionRule("11710").isSatisfiedBy(profile)).isFalse();
    }
}
