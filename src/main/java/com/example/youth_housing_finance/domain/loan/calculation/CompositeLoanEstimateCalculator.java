package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanComponentType;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CompositeLoanEstimateCalculator implements LoanEstimateCalculator {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal INTEREST_DIVISOR =
            new BigDecimal("1200");

    private final JsonLoanLimitPolicyEvaluator loanLimitPolicyEvaluator;

    @Override
    public boolean supports(LoanCalculationType calculationType) {
        return calculationType
                == LoanCalculationType.GUARANTEED_MONTHLY_RENT;
    }

    @Override
    public LoanInterestEstimate calculate(LoanCalculationContext context) {
        Objects.requireNonNull(context, "대출 계산 컨텍스트는 null일 수 없습니다");
        LoanApplicationScenario scenario = context.applicationScenario();
        LoanProductCalculationPolicy policy = context.calculationPolicy();
        validateCommonArguments(scenario, policy);

        JsonNode parameters = Objects.requireNonNull(
                policy.parameters(),
                "계산 정책 값은 null일 수 없습니다");
        JsonNode loanLimitPolicy = parameters.path("loanLimitPolicy");
        if (!loanLimitPolicy.isObject()) {
            throw new IllegalArgumentException(
                    "loanLimitPolicy에는 객체가 필요합니다");
        }

        JsonLoanLimitPolicyEvaluator.LoanLimitEvaluation limitEvaluation =
                loanLimitPolicyEvaluator.evaluate(
                        scenario,
                        loanLimitPolicy);

        BigDecimal depositCap = componentLimit(
                limitEvaluation,
                LoanComponentType.DEPOSIT);
        BigDecimal monthlyRentCap = componentLimit(
                limitEvaluation,
                LoanComponentType.MONTHLY_RENT);
        BigDecimal requestedAmount = scenario.requestedLoanAmount() == null
                ? limitEvaluation.totalLimit()
                : requireNonNegative(
                        scenario.requestedLoanAmount(),
                        "희망 대출금액");
        BigDecimal totalAllocation = won(min(
                requestedAmount,
                limitEvaluation.totalLimit()));

        ComponentRateRange depositRates = componentRateRange(
                parameters,
                LoanComponentType.DEPOSIT);
        ComponentRateRange monthlyRentRates = componentRateRange(
                parameters,
                LoanComponentType.MONTHLY_RENT);

        List<LoanAllocationEstimate> allocationOptions =
                allocationPriorities(parameters).stream()
                        .map(priority -> allocate(
                                priority,
                                totalAllocation,
                                depositCap,
                                monthlyRentCap,
                                depositRates,
                                monthlyRentRates))
                        .toList();

        return new LoanInterestEstimate(
                policy.productId(),
                null,
                limitEvaluation.totalLimit(),
                totalAllocation,
                allocationOptions,
                List.of(),
                stringList(
                        parameters.path("institutionReviewReasons"),
                        "기관 심사 사유"),
                stringList(
                        parameters.path("assumptions"),
                        "계산 가정")
        );
    }

    private BigDecimal componentLimit(
            JsonLoanLimitPolicyEvaluator.LoanLimitEvaluation evaluation,
            LoanComponentType componentType
    ) {
        BigDecimal value = evaluation.componentLimits().get(componentType);
        if (value == null) {
            throw new IllegalArgumentException(
                    componentType + " 대출한도 계산 결과가 필요합니다");
        }
        return value;
    }

    private List<LoanAllocationPriority> allocationPriorities(
            JsonNode parameters
    ) {
        JsonNode values = parameters.path("allocationPriorities");
        if (!values.isArray() || values.isEmpty()) {
            throw new IllegalArgumentException(
                    "allocationPriorities에는 하나 이상의 값이 필요합니다");
        }

        List<LoanAllocationPriority> result = new ArrayList<>();
        values.forEach(value -> {
            if (!value.isTextual()) {
                throw new IllegalArgumentException(
                        "allocationPriorities에는 문자열 배열이 필요합니다");
            }
            try {
                result.add(LoanAllocationPriority.valueOf(
                        value.textValue()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(
                        "지원하지 않는 대출 배분 우선순위입니다: "
                                + value.textValue(),
                        e);
            }
        });
        return List.copyOf(result);
    }

    private LoanAllocationEstimate allocate(
            LoanAllocationPriority priority,
            BigDecimal totalAllocation,
            BigDecimal depositCap,
            BigDecimal monthlyRentCap,
            ComponentRateRange depositRates,
            ComponentRateRange monthlyRentRates
    ) {
        BigDecimal depositAmount;
        BigDecimal monthlyRentAmount;

        if (priority == LoanAllocationPriority.DEPOSIT_FIRST) {
            depositAmount = min(depositCap, totalAllocation);
            monthlyRentAmount = min(
                    monthlyRentCap,
                    totalAllocation.subtract(depositAmount));
        } else {
            monthlyRentAmount = min(monthlyRentCap, totalAllocation);
            depositAmount = min(
                    depositCap,
                    totalAllocation.subtract(monthlyRentAmount));
        }

        LoanComponentEstimate depositEstimate = componentEstimate(
                LoanComponentType.DEPOSIT,
                won(depositAmount),
                depositRates);
        LoanComponentEstimate monthlyRentEstimate = componentEstimate(
                LoanComponentType.MONTHLY_RENT,
                won(monthlyRentAmount),
                monthlyRentRates);

        return new LoanAllocationEstimate(
                priority,
                List.of(depositEstimate, monthlyRentEstimate),
                depositAmount.add(monthlyRentAmount),
                depositEstimate.minimumMonthlyInterest()
                        .add(monthlyRentEstimate.minimumMonthlyInterest()),
                depositEstimate.maximumMonthlyInterest()
                        .add(monthlyRentEstimate.maximumMonthlyInterest())
        );
    }

    private LoanComponentEstimate componentEstimate(
            LoanComponentType componentType,
            BigDecimal amount,
            ComponentRateRange rates
    ) {
        return new LoanComponentEstimate(
                componentType,
                amount,
                rates.minimumInterestRate(),
                rates.maximumInterestRate(),
                monthlyInterest(amount, rates.minimumInterestRate()),
                monthlyInterest(amount, rates.maximumInterestRate())
        );
    }

    private ComponentRateRange componentRateRange(
            JsonNode parameters,
            LoanComponentType componentType
    ) {
        JsonNode interestRatePolicy = parameters.path("interestRatePolicy");
        if (!"INLINE".equals(
                interestRatePolicy.path("source").path("type").asText())) {
            throw new IllegalArgumentException(
                    "복합 대출상품 금리는 INLINE 출처여야 합니다");
        }

        JsonNode model = interestRatePolicy.path("model");
        if (!"COMPONENT_RATE_RANGE".equals(model.path("type").asText())) {
            throw new IllegalArgumentException(
                    "복합 대출상품 금리는 COMPONENT_RATE_RANGE 모델이어야 합니다");
        }

        JsonNode component = model.path("components")
                .path(componentType.name());
        if (!component.isObject()) {
            throw new IllegalArgumentException(
                    componentType + " 금리 정책이 필요합니다");
        }
        BigDecimal minimumRate = requiredNonNegativeDecimal(
                component,
                "minimumInterestRate");
        BigDecimal maximumRate = requiredNonNegativeDecimal(
                component,
                "maximumInterestRate");
        if (minimumRate.compareTo(maximumRate) > 0) {
            throw new IllegalArgumentException(
                    componentType + " 최저금리는 최고금리보다 클 수 없습니다");
        }
        return new ComponentRateRange(minimumRate, maximumRate);
    }

    private BigDecimal monthlyInterest(
            BigDecimal amount,
            BigDecimal annualInterestRate
    ) {
        return amount.multiply(annualInterestRate)
                .divide(INTEREST_DIVISOR, 0, RoundingMode.HALF_UP);
    }

    private void validateCommonArguments(
            LoanApplicationScenario scenario,
            LoanProductCalculationPolicy policy
    ) {
        Objects.requireNonNull(scenario, "대출 신청 시나리오는 null일 수 없습니다");
        Objects.requireNonNull(policy, "대출상품 계산 정책은 null일 수 없습니다");
        Objects.requireNonNull(
                scenario.contractType(),
                "계약 유형은 null일 수 없습니다");

        if (!supports(policy.calculationType())) {
            throw new IllegalArgumentException(
                    "지원하지 않는 대출 계산 유형입니다: "
                            + policy.calculationType());
        }
    }

    private BigDecimal requiredNonNegativeDecimal(
            JsonNode node,
            String fieldName
    ) {
        JsonNode value = node.path(fieldName);
        if (!value.isNumber() || value.decimalValue().compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(
                    fieldName + "에는 0 이상의 숫자가 필요합니다");
        }
        return value.decimalValue();
    }

    private List<String> stringList(JsonNode node, String fieldName) {
        if (node.isMissingNode() || node.isNull()) {
            return List.of();
        }
        if (!node.isArray()) {
            throw new IllegalArgumentException(
                    fieldName + "에는 문자열 배열이 필요합니다");
        }

        List<String> result = new ArrayList<>();
        node.forEach(item -> {
            if (!item.isTextual()) {
                throw new IllegalArgumentException(
                        fieldName + "에는 문자열 배열이 필요합니다");
            }
            result.add(item.textValue());
        });
        return List.copyOf(result);
    }

    private BigDecimal requireNonNegative(
            BigDecimal value,
            String fieldName
    ) {
        if (value == null || value.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(
                    fieldName + "은 0 이상이어야 합니다");
        }
        return value;
    }

    private BigDecimal won(BigDecimal value) {
        return value.setScale(0, RoundingMode.DOWN);
    }

    private BigDecimal min(BigDecimal first, BigDecimal... rest) {
        BigDecimal result = first;
        for (BigDecimal value : rest) {
            if (value.compareTo(result) < 0) {
                result = value;
            }
        }
        return result;
    }

    private record ComponentRateRange(
            BigDecimal minimumInterestRate,
            BigDecimal maximumInterestRate
    ) {
    }
}
