package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.ApplicantEmploymentStatus;
import com.example.youth_housing_finance.domain.loan.model.ApplicantMarriageStatus;
import com.example.youth_housing_finance.domain.loan.model.HouseholdRole;
import com.example.youth_housing_finance.domain.loan.model.LegalDongCode;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanContractType;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.example.youth_housing_finance.domain.loan.model.OwnedHome;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SingleAmountLoanEstimateCalculatorTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final LoanRateOptionProvider rateOptionProvider = (company, product) -> List.of(
            new LoanRateOption("D", "분할상환방식", "C", "변동금리",
                    new BigDecimal("3.76"), new BigDecimal("4.46"), new BigDecimal("3.96")),
            new LoanRateOption("S", "만기일시상환방식", "C", "변동금리",
                    new BigDecimal("3.76"), new BigDecimal("4.46"), new BigDecimal("4.25")),
            new LoanRateOption("S", "만기일시상환방식", "F", "고정금리",
                    new BigDecimal("5.30"), new BigDecimal("6.00"), null));
    private final SingleAmountLoanEstimateCalculator calculator =
            new SingleAmountLoanEstimateCalculator(
                    new JsonSingleLoanLimitPolicyEvaluator(),
                    rateOptionProvider);

    @Test
    void calculatesYouthBeotimokLimitAndIncomeTierRate() throws IOException {
        LoanInterestEstimate result = calculate(
                "NHUF_YOUTH_BEOTIMOK_JEONSE",
                applicant("2002-01-01", "35000000", false, 0),
                scenario(LoanContractType.NEW, "200000000", null, null,
                        "100000000", "1100000000"));

        assertThat(result.estimatedUpperLoanLimit()).isEqualByComparingTo("120000000");
        assertThat(result.estimatedLoanAmount()).isEqualByComparingTo("100000000");
        assertThat(result.rateOptions()).singleElement().satisfies(rate -> {
            assertThat(rate.minimumInterestRate()).isEqualByComparingTo("2.5");
            assertThat(rate.minimumMonthlyInterest()).isEqualByComparingTo("208333");
        });
    }

    @Test
    void renewalUsesDepositIncreaseAndIncomeDepositMatrix() throws IOException {
        LoanInterestEstimate result = calculate(
                "NHUF_NEWLYWED_JEONSE",
                applicant("1995-01-01", "50000000", false, 0),
                scenario(LoanContractType.RENEWAL, "200000000", "30000000", null,
                        null, "2600000000"));

        assertThat(result.estimatedUpperLoanLimit()).isEqualByComparingTo("30000000");
        assertThat(result.rateOptions()).singleElement().satisfies(rate -> {
            assertThat(rate.minimumInterestRate()).isEqualByComparingTo("2.9");
            assertThat(rate.minimumMonthlyInterest()).isEqualByComparingTo("72500");
        });
    }

    @Test
    void calculatesFixedRateMonthlyRentLoan() throws IOException {
        LoanInterestEstimate result = calculate(
                "NHUF_HOUSING_STABILITY_MONTHLY_RENT_GENERAL",
                applicant("1995-01-01", "40000000", false, 0),
                scenario(LoanContractType.NEW, "50000000", null, "700000",
                        null, "1100000000"));

        assertThat(result.estimatedUpperLoanLimit()).isEqualByComparingTo("14400000");
        assertThat(result.rateOptions()).singleElement().satisfies(rate -> {
            assertThat(rate.minimumInterestRate()).isEqualByComparingTo("1.8");
            assertThat(rate.minimumMonthlyInterest()).isEqualByComparingTo("21600");
        });
    }

    @Test
    void newbornHighIncomeRateRequiresDualIncomeAndUsesMatrix() throws IOException {
        LoanInterestEstimate result = calculate(
                "NHUF_NEWBORN_SPECIAL_BEOTIMOK",
                applicant("1995-01-01", "160000000", true, 0),
                scenario(LoanContractType.NEW, "120000000", null, null,
                        "90000000", "1100000000"));

        assertThat(result.estimatedUpperLoanLimit()).isEqualByComparingTo("96000000");
        assertThat(result.rateOptions()).singleElement().satisfies(rate -> {
            assertThat(rate.minimumInterestRate()).isEqualByComparingTo("3.8");
            assertThat(rate.minimumMonthlyInterest()).isEqualByComparingTo("285000");
        });
    }

    @Test
    void beotimokPreferentialHouseholdUsesHigherRegionalLimitAndRatio() throws IOException {
        LoanApplicantProfile newlywed = applicant(
                "1995-01-01", "50000000", false, 0);
        LoanInterestEstimate result = calculate(
                "NHUF_BEOTIMOK_JEONSE",
                newlywed,
                scenario(LoanContractType.NEW, "300000000", null, null,
                        null, "1100000000"));

        assertThat(result.estimatedUpperLoanLimit()).isEqualByComparingTo("240000000");
        assertThat(result.rateOptions()).singleElement().satisfies(rate ->
                assertThat(rate.minimumInterestRate()).isEqualByComparingTo("3.2"));
    }

    @Test
    void beotimokSingleApplicantUsesGeneralHouseholdPolicyWithoutMarriageDuration()
            throws IOException {
        LoanInterestEstimate result = calculate(
                "NHUF_BEOTIMOK_JEONSE",
                singleApplicant("2000-01-01", "30000000"),
                scenario(LoanContractType.NEW, "100000000", null, null,
                        "80000000", "1100000000"));

        assertThat(result.estimatedUpperLoanLimit())
                .isEqualByComparingTo("70000000");
        assertThat(result.estimatedLoanAmount())
                .isEqualByComparingTo("70000000");
        assertThat(result.rateOptions()).singleElement().satisfies(rate ->
                assertThat(rate.minimumInterestRate())
                        .isEqualByComparingTo("2.8"));
    }

    @Test
    void finlifeRateOptionsCalculateInterestOnlyForBulletRepayment() throws IOException {
        LoanInterestEstimate result = calculate(
                "WOORI_JEONSE_HF_GUARANTEE",
                applicant("1995-01-01", "40000000", false, 0),
                scenario(LoanContractType.NEW, "300000000", null, null,
                        "200000000", "1100000000"));

        assertThat(result.estimatedUpperLoanLimit()).isEqualByComparingTo("240000000");
        assertThat(result.rateOptions()).hasSize(3);
        assertThat(result.rateOptions().get(0).monthlyInterestCalculated()).isFalse();
        assertThat(result.rateOptions().get(1).monthlyInterestCalculated()).isTrue();
        assertThat(result.rateOptions().get(1).minimumMonthlyInterest())
                .isEqualByComparingTo("626667");
        assertThat(result.rateOptions().get(1).interestRateMayChange()).isTrue();
        assertThat(result.rateOptions().get(2).interestRateMayChange()).isFalse();
    }

    @Test
    void calculatesCreditBasedLimitRangeAndUsesRequestedAmount() throws IOException {
        LoanInterestEstimate result = calculate(
                "WOORI_SMART_JEONSE_SGI",
                applicant("1995-01-01", "40000000", false, 0),
                scenario(LoanContractType.NEW, "400000000", null, null,
                        "100000000", "1100000000"));

        assertThat(result.referenceLowerLoanLimit()).isEqualByComparingTo("150000000");
        assertThat(result.estimatedUpperLoanLimit()).isEqualByComparingTo("320000000");
        assertThat(result.estimatedLoanAmount()).isEqualByComparingTo("100000000");
        assertThat(result.rateOptions().get(1).minimumMonthlyInterest())
                .isEqualByComparingTo("313333");
    }

    @Test
    void calculatesInlineIbkRateOptions() throws IOException {
        LoanInterestEstimate result = calculate(
                "IBK_I_ONE_JEONSE_SGI",
                applicant("1995-01-01", "40000000", false, 0),
                scenario(LoanContractType.NEW, "300000000", null, null,
                        "100000000", "1100000000"));

        assertThat(result.referenceLowerLoanLimit()).isEqualByComparingTo("5000000");
        assertThat(result.estimatedUpperLoanLimit()).isEqualByComparingTo("240000000");
        assertThat(result.rateOptions()).hasSize(2).allSatisfy(rate ->
                assertThat(rate.monthlyInterestCalculated()).isTrue());
        assertThat(result.rateOptions().get(0).minimumMonthlyInterest())
                .isEqualByComparingTo("412750");
    }

    private LoanInterestEstimate calculate(
            String productId,
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario
    ) throws IOException {
        return calculator.calculate(new LoanCalculationContext(
                applicant,
                scenario,
                policy(productId),
                LocalDate.of(2026, 7, 31)));
    }

    private LoanProductCalculationPolicy policy(String productId) throws IOException {
        try (InputStream input = getClass().getResourceAsStream(
                "/seed/loan-product-calculation-policies.json")) {
            if (input == null) throw new IllegalStateException("계산 정책 Seed를 찾을 수 없습니다");
            for (JsonNode item : objectMapper.readTree(input)) {
                if (productId.equals(item.path("productId").textValue())) {
                    return new LoanProductCalculationPolicy(
                            productId,
                            LoanCalculationType.valueOf(item.path("calculationType").textValue()),
                            item.path("parameters"));
                }
            }
        }
        throw new IllegalArgumentException("계산 정책을 찾을 수 없습니다: " + productId);
    }

    private LoanApplicantProfile applicant(
            String birthDate,
            String income,
            boolean dualIncome,
            int ownedHomeCount
    ) {
        return new LoanApplicantProfile(
                null,
                LocalDate.parse(birthDate),
                ApplicantMarriageStatus.MARRIED,
                24,
                HouseholdRole.HEAD,
                true,
                true,
                new BigDecimal(income),
                dualIncome,
                ApplicantEmploymentStatus.EMPLOYED,
                24,
                new BigDecimal("100000000"),
                new BigDecimal("50000000"),
                0,
                null,
                ownedHomeCount == 0
                        ? List.of()
                        : java.util.Collections.nCopies(
                                ownedHomeCount,
                                new OwnedHome(null, null, null, null, null, null)),
                false,
                Set.of());
    }

    private LoanApplicantProfile singleApplicant(
            String birthDate,
            String income
    ) {
        return new LoanApplicantProfile(
                null,
                LocalDate.parse(birthDate),
                ApplicantMarriageStatus.SINGLE,
                null,
                HouseholdRole.HEAD,
                true,
                true,
                new BigDecimal(income),
                null,
                ApplicantEmploymentStatus.EMPLOYED,
                24,
                new BigDecimal("100000000"),
                new BigDecimal("50000000"),
                0,
                null,
                List.of(),
                false,
                Set.of());
    }

    private LoanApplicationScenario scenario(
            LoanContractType contractType,
            String deposit,
            String increase,
            String monthlyRent,
            String requested,
            String regionCode
    ) {
        return new LoanApplicationScenario(
                null,
                null,
                contractType,
                monthlyRent == null ? LoanHousingType.JEONSE : LoanHousingType.WOLSE,
                null,
                new LegalDongCode(regionCode, "테스트 지역"),
                null,
                new BigDecimal(deposit),
                increase == null ? null : new BigDecimal(increase),
                monthlyRent == null ? null : new BigDecimal(monthlyRent),
                null,
                requested == null ? null : new BigDecimal(requested),
                null);
    }
}
