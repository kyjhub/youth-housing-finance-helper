package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanComponentType;
import com.example.youth_housing_finance.domain.loan.model.LoanContractType;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTermDetail;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTerms;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class YouthGuaranteedMonthlyRentLoanEstimateCalculatorTest {

    private static final String PRODUCT_ID =
            "NHUF_YOUTH_GUARANTEED_MONTHLY_RENT";

    private final YouthGuaranteedMonthlyRentLoanEstimateCalculator calculator =
            new YouthGuaranteedMonthlyRentLoanEstimateCalculator();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void calculatesDepositFirstAndMonthlyRentFirstForNewContract()
            throws JsonProcessingException {
        LoanInterestEstimate result = calculator.calculate(
                scenario(
                        LoanContractType.NEW,
                        "65000000",
                        null,
                        "700000",
                        "50000000"),
                terms(),
                policy());

        assertThat(result.requiresInstitutionReview()).isTrue();
        assertThat(result.reviewReasons()).hasSize(2);

        LoanAllocationEstimate depositFirst = option(
                result,
                LoanAllocationPriority.DEPOSIT_FIRST);
        assertThat(depositFirst.totalEstimatedLoanAmount())
                .isEqualByComparingTo("50000000");
        assertThat(component(depositFirst, LoanComponentType.DEPOSIT)
                .estimatedLoanAmount()).isEqualByComparingTo("45000000");
        assertThat(component(depositFirst, LoanComponentType.MONTHLY_RENT)
                .estimatedLoanAmount()).isEqualByComparingTo("5000000");
        assertThat(depositFirst.minimumMonthlyInterest())
                .isEqualByComparingTo("48750");
        assertThat(depositFirst.maximumMonthlyInterest())
                .isEqualByComparingTo("52917");

        LoanAllocationEstimate monthlyRentFirst = option(
                result,
                LoanAllocationPriority.MONTHLY_RENT_FIRST);
        assertThat(monthlyRentFirst.totalEstimatedLoanAmount())
                .isEqualByComparingTo("50000000");
        assertThat(component(monthlyRentFirst, LoanComponentType.DEPOSIT)
                .estimatedLoanAmount()).isEqualByComparingTo("38000000");
        assertThat(component(monthlyRentFirst, LoanComponentType.MONTHLY_RENT)
                .estimatedLoanAmount()).isEqualByComparingTo("12000000");
        assertThat(monthlyRentFirst.minimumMonthlyInterest())
                .isEqualByComparingTo("41167");
        assertThat(monthlyRentFirst.maximumMonthlyInterest())
                .isEqualByComparingTo("51167");
    }

    @Test
    void appliesDepositIncreaseAmountForRenewalContract()
            throws JsonProcessingException {
        LoanInterestEstimate result = calculator.calculate(
                scenario(
                        LoanContractType.RENEWAL,
                        "70000000",
                        "10000000",
                        "700000",
                        "20000000"),
                terms(),
                policy());

        LoanAllocationEstimate depositFirst = option(
                result,
                LoanAllocationPriority.DEPOSIT_FIRST);
        assertThat(component(depositFirst, LoanComponentType.DEPOSIT)
                .estimatedLoanAmount()).isEqualByComparingTo("10000000");
        assertThat(component(depositFirst, LoanComponentType.MONTHLY_RENT)
                .estimatedLoanAmount()).isEqualByComparingTo("10000000");

        LoanAllocationEstimate monthlyRentFirst = option(
                result,
                LoanAllocationPriority.MONTHLY_RENT_FIRST);
        assertThat(component(monthlyRentFirst, LoanComponentType.DEPOSIT)
                .estimatedLoanAmount()).isEqualByComparingTo("8000000");
        assertThat(component(monthlyRentFirst, LoanComponentType.MONTHLY_RENT)
                .estimatedLoanAmount()).isEqualByComparingTo("12000000");
    }

    @Test
    void usesDepositPlusTwentyFourMonthsRentAsJeonseAmount()
            throws JsonProcessingException {
        LoanInterestEstimate result = calculator.calculate(
                scenario(
                        LoanContractType.NEW,
                        "30000000",
                        null,
                        "500000",
                        "30000000"),
                terms(),
                policy());

        LoanAllocationEstimate depositFirst = option(
                result,
                LoanAllocationPriority.DEPOSIT_FIRST);
        assertThat(component(depositFirst, LoanComponentType.DEPOSIT)
                .estimatedLoanAmount()).isEqualByComparingTo("29400000");
        assertThat(component(depositFirst, LoanComponentType.MONTHLY_RENT)
                .estimatedLoanAmount()).isEqualByComparingTo("600000");
    }

    @Test
    void requiresDepositIncreaseAmountForRenewalContract()
            throws JsonProcessingException {
        LoanApplicationScenario scenario = scenario(
                LoanContractType.RENEWAL,
                "70000000",
                null,
                "700000",
                "20000000");

        assertThatThrownBy(() -> calculator.calculate(
                scenario,
                terms(),
                policy()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("보증금 증액분");
    }

    private LoanAllocationEstimate option(
            LoanInterestEstimate estimate,
            LoanAllocationPriority priority
    ) {
        return estimate.allocationOptions().stream()
                .filter(option -> option.priority() == priority)
                .findFirst()
                .orElseThrow();
    }

    private LoanComponentEstimate component(
            LoanAllocationEstimate estimate,
            LoanComponentType componentType
    ) {
        return estimate.components().stream()
                .filter(component -> component.componentType() == componentType)
                .findFirst()
                .orElseThrow();
    }

    private LoanProductTerms terms() {
        return new LoanProductTerms(
                PRODUCT_ID,
                List.of(
                        new LoanProductTermDetail(
                                LoanComponentType.DEPOSIT,
                                new BigDecimal("1.3"),
                                new BigDecimal("1.3"),
                                45_000_000L,
                                "보증금 금리",
                                "보증금 한도"),
                        new LoanProductTermDetail(
                                LoanComponentType.MONTHLY_RENT,
                                new BigDecimal("0.0"),
                                new BigDecimal("1.0"),
                                12_000_000L,
                                "월세금 금리",
                                "월세금 한도")
                ),
                "주의사항",
                "https://example.com",
                LocalDate.of(2026, 7, 31)
        );
    }

    private LoanProductCalculationPolicy policy()
            throws JsonProcessingException {
        return new LoanProductCalculationPolicy(
                PRODUCT_ID,
                LoanCalculationType.GUARANTEED_MONTHLY_RENT,
                objectMapper.readTree("""
                        {
                          "termMonths": 24,
                          "maximumMonthlyRentLoanAmount": 500000,
                          "newContractDepositRatio": 0.70,
                          "newContractCombinedRatio": 0.80,
                          "renewalDepositRatio": 0.70,
                          "institutionReviewReasons": [
                            "HUG 보증한도 미반영",
                            "자산심사 가산금리 미반영"
                          ]
                        }
                        """)
        );
    }

    private LoanApplicationScenario scenario(
            LoanContractType contractType,
            String deposit,
            String depositIncreaseAmount,
            String monthlyRent,
            String requestedLoanAmount
    ) {
        return new LoanApplicationScenario(
                null,
                null,
                contractType,
                LoanHousingType.WOLSE,
                null,
                null,
                null,
                null,
                new BigDecimal(deposit),
                depositIncreaseAmount == null
                        ? null
                        : new BigDecimal(depositIncreaseAmount),
                new BigDecimal(monthlyRent),
                BigDecimal.ZERO,
                null,
                new BigDecimal(requestedLoanAmount),
                null
        );
    }
}
