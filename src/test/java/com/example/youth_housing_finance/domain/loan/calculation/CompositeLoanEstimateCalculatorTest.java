package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanComponentType;
import com.example.youth_housing_finance.domain.loan.model.LoanContractType;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTermDetail;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTerms;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompositeLoanEstimateCalculatorTest {

    private static final String PRODUCT_ID =
            "NHUF_YOUTH_GUARANTEED_MONTHLY_RENT";

    private final CompositeLoanEstimateCalculator calculator =
            new CompositeLoanEstimateCalculator(
                    new JsonLoanLimitPolicyEvaluator());
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void calculatesDepositFirstAndMonthlyRentFirstForNewContract()
            throws IOException {
        LoanInterestEstimate result = calculate(
                scenario(
                        LoanContractType.NEW,
                        "65000000",
                        null,
                        "700000",
                        "50000000"),
                policy());

        assertThat(result.requiresInstitutionReview()).isTrue();
        assertThat(result.reviewReasons()).hasSize(3);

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
            throws IOException {
        LoanInterestEstimate result = calculate(
                scenario(
                        LoanContractType.RENEWAL,
                        "70000000",
                        "10000000",
                        "700000",
                        "20000000"),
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
            throws IOException {
        LoanInterestEstimate result = calculate(
                scenario(
                        LoanContractType.NEW,
                        "30000000",
                        null,
                        "500000",
                        "30000000"),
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
            throws IOException {
        LoanApplicationScenario scenario = scenario(
                LoanContractType.RENEWAL,
                "70000000",
                null,
                "700000",
                "20000000");

        assertThatThrownBy(() -> calculate(scenario, policy()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("보증금 증액분");
    }

    private LoanInterestEstimate calculate(
            LoanApplicationScenario scenario,
            LoanProductCalculationPolicy policy
    ) {
        return calculator.calculate(new LoanCalculationContext(
                null,
                scenario,
                terms(),
                policy,
                LocalDate.of(2026, 7, 31)));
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
            throws IOException {
        try (InputStream input = getClass().getResourceAsStream(
                "/seed/loan-product-calculation-policies.json")) {
            if (input == null) {
                throw new IllegalStateException(
                        "대출상품 계산 정책 Seed를 찾을 수 없습니다");
            }

            for (JsonNode item : objectMapper.readTree(input)) {
                if (PRODUCT_ID.equals(
                        item.path("productId").textValue())) {
                    return new LoanProductCalculationPolicy(
                            item.path("productId").textValue(),
                            LoanCalculationType.valueOf(
                                    item.path("calculationType")
                                            .textValue()),
                            item.path("parameters")
                    );
                }
            }
            throw new IllegalStateException(
                    "청년전용 보증부월세대출 계산 정책을 찾을 수 없습니다");
        }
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
