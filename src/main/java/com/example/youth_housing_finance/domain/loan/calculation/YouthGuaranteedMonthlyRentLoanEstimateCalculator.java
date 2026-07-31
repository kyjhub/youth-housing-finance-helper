package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanComponentType;
import com.example.youth_housing_finance.domain.loan.model.LoanContractType;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTermDetail;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTerms;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class YouthGuaranteedMonthlyRentLoanEstimateCalculator
        implements LoanEstimateCalculator {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal INTEREST_DIVISOR =
            new BigDecimal("1200");
    private static final List<String> ASSUMPTIONS = List.of(
            "월세금 대출 이자는 24개월분이 모두 실행된 최대 잔액을 기준으로 계산합니다.",
            "보증금 우선과 월세금 우선 결과는 전체 희망 대출금액을 각 구성요소에 배분한 예상치입니다."
    );

    @Override
    public boolean supports(LoanCalculationType calculationType) {
        return calculationType
                == LoanCalculationType.GUARANTEED_MONTHLY_RENT;
    }

    @Override
    public LoanInterestEstimate calculate(
            LoanApplicationScenario scenario,
            LoanProductTerms terms,
            LoanProductCalculationPolicy policy
    )
    {
        validateCommonArguments(scenario, terms, policy);

        PolicyParameters parameters = parseParameters(policy.parameters());
        LoanProductTermDetail depositTerms =
                findTerms(terms, LoanComponentType.DEPOSIT);
        LoanProductTermDetail monthlyRentTerms =
                findTerms(terms, LoanComponentType.MONTHLY_RENT);

        BigDecimal depositCap = calculateDepositCap(scenario, depositTerms, parameters);
        BigDecimal monthlyRentCap = calculateMonthlyRentCap(scenario, monthlyRentTerms, parameters);

        BigDecimal totalAvailable = depositCap.add(monthlyRentCap);

        BigDecimal contractCap = scenario.contractType() == LoanContractType.NEW
                ? percentage(
                        calculateJeonseAmount(
                                scenario,
                                parameters.termMonths()),
                        parameters.newContractCombinedRatio())
                : totalAvailable;
        BigDecimal requestedAmount = scenario.requestedLoanAmount() == null
                ? totalAvailable
                : requireNonNegative(
                        scenario.requestedLoanAmount(),
                        "희망 대출금액");
        BigDecimal totalAllocation = won(min(
                requestedAmount,
                totalAvailable,
                contractCap));

        LoanAllocationEstimate depositFirst = allocate(
                LoanAllocationPriority.DEPOSIT_FIRST,
                totalAllocation,
                depositCap,
                monthlyRentCap,
                depositTerms,
                monthlyRentTerms);
        LoanAllocationEstimate monthlyRentFirst = allocate(
                LoanAllocationPriority.MONTHLY_RENT_FIRST,
                totalAllocation,
                depositCap,
                monthlyRentCap,
                depositTerms,
                monthlyRentTerms);

        List<String> reviewReasons =
                parameters.institutionReviewReasons();

        return new LoanInterestEstimate(
                terms.productId(),
                List.of(depositFirst, monthlyRentFirst),
                reviewReasons,
                ASSUMPTIONS
        );
    }

    private BigDecimal calculateDepositCap(
            LoanApplicationScenario scenario,
            LoanProductTermDetail terms,
            PolicyParameters parameters
    )
    {
        BigDecimal advertisedMaximum = advertisedMaximum(terms);
        BigDecimal deposit = requireNonNegative(scenario.deposit(), "보증금");

        if (scenario.contractType() == LoanContractType.NEW)
        {
            BigDecimal jeonseAmount = calculateJeonseAmount(
                    scenario,
                    parameters.termMonths());
            return won(min(
                    advertisedMaximum,
                    percentage(
                            jeonseAmount,
                            parameters.newContractDepositRatio())));
        }

        BigDecimal increaseAmount = requireNonNegative(scenario.depositIncreaseAmount(),
                "갱신계약 보증금 증액분");
        if (increaseAmount.compareTo(deposit) > 0)
        {
            throw new IllegalArgumentException("보증금 증액분은 갱신 후 전체 보증금을 초과할 수 없습니다");
        }

        return won(min(
                advertisedMaximum,
                increaseAmount,
                percentage(
                        deposit,
                        parameters.renewalDepositRatio())));
    }

    private BigDecimal calculateMonthlyRentCap(
            LoanApplicationScenario scenario,
            LoanProductTermDetail terms,
            PolicyParameters parameters
    ) {
        BigDecimal monthlyRent =
                requireNonNegative(scenario.monthlyRent(), "월세");
        BigDecimal monthlyLoanAmount = min(
                monthlyRent,
                parameters.maximumMonthlyRentLoanAmount());
        BigDecimal termAmount = monthlyLoanAmount.multiply(
                BigDecimal.valueOf(parameters.termMonths()));

        return won(min(advertisedMaximum(terms), termAmount));
    }

    private BigDecimal calculateJeonseAmount(LoanApplicationScenario scenario, int termMonths)
    {
        BigDecimal deposit =
                requireNonNegative(scenario.deposit(), "보증금");
        BigDecimal monthlyRent =
                requireNonNegative(scenario.monthlyRent(), "월세");

        return deposit.add(monthlyRent.multiply(
                BigDecimal.valueOf(termMonths)));
    }

    private LoanAllocationEstimate allocate(
            LoanAllocationPriority priority,
            BigDecimal totalAllocation,
            BigDecimal depositCap,
            BigDecimal monthlyRentCap,
            LoanProductTermDetail depositTerms,
            LoanProductTermDetail monthlyRentTerms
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
                depositTerms);
        LoanComponentEstimate monthlyRentEstimate = componentEstimate(
                LoanComponentType.MONTHLY_RENT,
                won(monthlyRentAmount),
                monthlyRentTerms);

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
            LoanProductTermDetail terms
    ) {
        BigDecimal minimumRate = Objects.requireNonNull(
                terms.minimumInterestRate(),
                componentType + " 최저금리가 필요합니다");
        BigDecimal maximumRate = Objects.requireNonNull(
                terms.maximumInterestRate(),
                componentType + " 최고금리가 필요합니다");

        return new LoanComponentEstimate(
                componentType,
                amount,
                minimumRate,
                maximumRate,
                monthlyInterest(amount, minimumRate),
                monthlyInterest(amount, maximumRate)
        );
    }

    private BigDecimal monthlyInterest(
            BigDecimal amount,
            BigDecimal annualInterestRate
    ) {
        return amount.multiply(annualInterestRate)
                .divide(INTEREST_DIVISOR, 0, RoundingMode.HALF_UP);
    }

    private BigDecimal advertisedMaximum(LoanProductTermDetail terms)
    {
        Long amount = Objects.requireNonNull(
                terms.advertisedMaximumLoanAmount(),
                terms.componentType() + " 공개 최대한도가 필요합니다");
        return BigDecimal.valueOf(amount);
    }

    private LoanProductTermDetail findTerms(LoanProductTerms terms, LoanComponentType componentType)
    {
        return terms.details().stream()
                .filter(detail -> detail.componentType() == componentType)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        componentType + " 상세정보가 필요합니다"));
    }

    private void validateCommonArguments(
            LoanApplicationScenario scenario,
            LoanProductTerms terms,
            LoanProductCalculationPolicy policy
    )
    {
        Objects.requireNonNull(scenario, "대출 신청 시나리오는 null일 수 없습니다");
        Objects.requireNonNull(terms, "대출상품 상세정보는 null일 수 없습니다");
        Objects.requireNonNull(policy, "대출상품 계산 정책은 null일 수 없습니다");
        Objects.requireNonNull(
                scenario.contractType(),
                "계약 유형은 null일 수 없습니다");

        if (!supports(policy.calculationType())) {
            throw new IllegalArgumentException(
                    "지원하지 않는 대출 계산 유형입니다: "
                            + policy.calculationType());
        }
        if (!Objects.equals(terms.productId(), policy.productId())) {
            throw new IllegalArgumentException(
                    "대출상품 상세정보와 계산 정책의 상품 ID가 일치하지 않습니다");
        }
    }

    private PolicyParameters parseParameters(JsonNode parameters) {
        Objects.requireNonNull(parameters, "계산 정책 값은 null일 수 없습니다");

        return new PolicyParameters(
                requiredPositiveInt(parameters, "termMonths"),
                requiredNonNegativeDecimal(
                        parameters,
                        "maximumMonthlyRentLoanAmount"),
                requiredRatio(parameters, "newContractDepositRatio"),
                requiredRatio(parameters, "newContractCombinedRatio"),
                requiredRatio(parameters, "renewalDepositRatio"),
                stringList(parameters.path("institutionReviewReasons"))
        );
    }

    private int requiredPositiveInt(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.canConvertToInt() || value.intValue() <= 0) {
            throw new IllegalArgumentException(
                    field + "에는 양의 정수가 필요합니다");
        }
        return value.intValue();
    }

    private BigDecimal requiredNonNegativeDecimal(
            JsonNode node,
            String field
    ) {
        JsonNode value = node.path(field);
        if (!value.isNumber()
                || value.decimalValue().compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(
                    field + "에는 0 이상의 숫자가 필요합니다");
        }
        return value.decimalValue();
    }

    private BigDecimal requiredRatio(JsonNode node, String field) {
        BigDecimal value = requiredNonNegativeDecimal(node, field);
        if (value.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException(
                    field + "에는 0 이상 1 이하의 비율이 필요합니다");
        }
        return value;
    }

    private List<String> stringList(JsonNode node) {
        if (node.isMissingNode() || node.isNull()) {
            return List.of();
        }
        if (!node.isArray()) {
            throw new IllegalArgumentException(
                    "기관 심사 사유에는 문자열 배열이 필요합니다");
        }

        List<String> result = new ArrayList<>();
        node.forEach(item -> {
            if (!item.isTextual()) {
                throw new IllegalArgumentException(
                        "기관 심사 사유에는 문자열 배열이 필요합니다");
            }
            result.add(item.textValue());
        });
        return List.copyOf(result);
    }

    private BigDecimal percentage(BigDecimal amount, BigDecimal ratio)
    {
        return amount.multiply(ratio);
    }

    private BigDecimal requireNonNegative(BigDecimal value, String fieldName)
    {
        if (value == null || value.compareTo(ZERO) < 0)
        {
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

    private record PolicyParameters(
            int termMonths,
            BigDecimal maximumMonthlyRentLoanAmount,
            BigDecimal newContractDepositRatio,
            BigDecimal newContractCombinedRatio,
            BigDecimal renewalDepositRatio,
            List<String> institutionReviewReasons
    ) {
    }
}
