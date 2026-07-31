package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 금리와 월 이자를 계산
 */
@Service
@RequiredArgsConstructor
public class SingleAmountLoanEstimateCalculator implements LoanEstimateCalculator {

    private static final BigDecimal INTEREST_DIVISOR = new BigDecimal("1200");
    private static final Set<LoanCalculationType> SUPPORTED_TYPES = Set.of(
            LoanCalculationType.INCOME_TIERED_JEONSE,
            LoanCalculationType.INCOME_AND_DEPOSIT_TIERED_JEONSE,
            LoanCalculationType.FIXED_RATE_MONTHLY_RENT,
            LoanCalculationType.RATE_OPTION_JEONSE);

    private final JsonSingleLoanLimitPolicyEvaluator loanLimitPolicyEvaluator;
    private final LoanRateOptionProvider loanRateOptionProvider;

    @Override
    public boolean supports(LoanCalculationType calculationType) {
        return SUPPORTED_TYPES.contains(calculationType);
    }

    @Override
    public LoanInterestEstimate calculate(LoanCalculationContext context)
    {
        validate(context);
        LoanApplicantProfile applicant = context.applicantProfile();
        LoanApplicationScenario scenario = context.applicationScenario();
        LoanProductCalculationPolicy policy = context.calculationPolicy();
        JsonNode parameters = policy.parameters();

        JsonSingleLoanLimitPolicyEvaluator.LoanLimitEvaluation limit =
                loanLimitPolicyEvaluator.evaluate(applicant, scenario, parameters, context.applicationDate());

        JsonNode ratePolicy = requiredObject(parameters, "interestRatePolicy");
        JsonNode source = requiredObject(ratePolicy, "source");
        JsonNode model = requiredObject(ratePolicy, "model");
        List<LoanRateOption> options = rateOptions(
                source,
                model,
                applicant,
                scenario);
        List<LoanRateOptionEstimate> estimates = estimates(
                options,
                model,
                scenario,
                limit.estimatedLoanAmount());

        return new LoanInterestEstimate(
                policy.productId(),
                limit.referenceLowerLoanLimit(),
                limit.estimatedUpperLoanLimit(),
                limit.estimatedLoanAmount(),
                List.of(),
                estimates,
                stringList(parameters.path("institutionReviewReasons"), "기관 심사 사유"),
                stringList(parameters.path("assumptions"), "계산 가정"));
    }

    private List<LoanRateOption> rateOptions(
            JsonNode source,
            JsonNode model,
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario
    ) {
        String sourceType = requiredText(source, "type");
        String modelType = requiredText(model, "type");
        if ("FINLIFE_DB".equals(sourceType)) {
            if (!"RATE_OPTIONS".equals(modelType)) {
                throw new IllegalArgumentException("Finlife DB 금리는 RATE_OPTIONS 모델만 지원합니다");
            }
            List<LoanRateOption> options = loanRateOptionProvider.findLatest(
                    requiredText(source, "financialCompanyNumber"),
                    requiredText(source, "financialProductCode"));
            if (options.isEmpty()) {
                throw new IllegalArgumentException("Finlife DB에서 대출금리 옵션을 찾을 수 없습니다");
            }
            return options;
        }
        if (!"INLINE".equals(sourceType)) {
            throw new IllegalArgumentException("지원하지 않는 금리 출처입니다: " + sourceType);
        }

        return switch (modelType) {
            case "INCOME_TIER" -> List.of(singleRate(
                    incomeTierRate(model, applicant)));
            case "INCOME_DEPOSIT_MATRIX" -> List.of(singleRate(
                    matrixRate(model, applicant, scenario)));
            case "FIXED" -> List.of(singleRate(
                    requiredNonNegativeDecimal(model, "interestRate")));
            case "RATE_OPTIONS" -> inlineRateOptions(model.path("options"));
            default -> throw new IllegalArgumentException("지원하지 않는 금리 모델입니다: " + modelType);
        };
    }

    private BigDecimal incomeTierRate(JsonNode model, LoanApplicantProfile applicant) {
        BigDecimal income = requireNonNegative(applicant.annualIncome(), "연소득");
        JsonNode tiers = model.path("tiers");
        if (!tiers.isArray() || tiers.isEmpty()) {
            throw new IllegalArgumentException("소득별 금리구간이 필요합니다");
        }
        for (JsonNode tier : tiers) {
            if (income.compareTo(requiredNonNegativeDecimal(tier, "maximumAnnualIncome")) <= 0) {
                return requiredNonNegativeDecimal(tier, "interestRate");
            }
        }
        throw new IllegalArgumentException("연소득에 해당하는 금리구간이 없습니다");
    }

    private BigDecimal matrixRate(
            JsonNode model,
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario
    ) {
        validateRateEligibility(model.path("eligibilityRules"), applicant);
        BigDecimal income = requireNonNegative(applicant.annualIncome(), "연소득");
        BigDecimal deposit = requireNonNegative(scenario.deposit(), "보증금");
        int incomeIndex = thresholdIndex(model.path("incomeThresholds"), income, "소득");
        int depositIndex = thresholdIndexAllowAbove(
                model.path("depositThresholds"), deposit, "보증금");
        JsonNode rates = model.path("rates");
        if (!rates.isArray() || incomeIndex >= rates.size()
                || !rates.get(incomeIndex).isArray()
                || depositIndex >= rates.get(incomeIndex).size()) {
            throw new IllegalArgumentException("소득·보증금 금리표의 행과 열이 올바르지 않습니다");
        }
        JsonNode rate = rates.get(incomeIndex).get(depositIndex);
        if (!rate.isNumber()) {
            throw new IllegalArgumentException("소득·보증금 금리표에는 숫자 금리가 필요합니다");
        }
        return requireNonNegative(rate.decimalValue(), "금리");
    }

    private void validateRateEligibility(JsonNode rules, LoanApplicantProfile applicant) {
        if (rules.isMissingNode()) return;
        if (!rules.isArray()) throw new IllegalArgumentException("eligibilityRules에는 규칙 배열이 필요합니다");
        BigDecimal income = requireNonNegative(applicant.annualIncome(), "연소득");
        for (JsonNode rule : rules) {
            JsonNode when = rule.path("when");
            if ("ANNUAL_INCOME".equals(when.path("field").asText())
                    && "GT".equals(when.path("operator").asText())
                    && income.compareTo(requiredNonNegativeDecimal(when, "value")) > 0) {
                JsonNode required = rule.path("requires");
                boolean satisfied = "IS_DUAL_INCOME_HOUSEHOLD".equals(required.path("field").asText())
                        && "EQ".equals(required.path("operator").asText())
                        && required.path("value").asBoolean() == Boolean.TRUE.equals(applicant.dualIncomeHousehold());
                if (!satisfied) {
                    throw new IllegalArgumentException(rule.path("message").asText("금리 적용 조건을 충족하지 않습니다"));
                }
            }
        }
    }

    private int thresholdIndex(JsonNode thresholds, BigDecimal value, String name) {
        if (!thresholds.isArray() || thresholds.isEmpty()) {
            throw new IllegalArgumentException(name + " 금리구간이 필요합니다");
        }
        for (int i = 0; i < thresholds.size(); i++) {
            if (value.compareTo(thresholds.get(i).decimalValue()) <= 0) return i;
        }
        throw new IllegalArgumentException(name + "에 해당하는 금리구간이 없습니다");
    }

    private int thresholdIndexAllowAbove(JsonNode thresholds, BigDecimal value, String name) {
        if (!thresholds.isArray()) throw new IllegalArgumentException(name + " 금리구간 배열이 필요합니다");
        for (int i = 0; i < thresholds.size(); i++) {
            if (!thresholds.get(i).isNumber()) throw new IllegalArgumentException(name + " 금리구간에는 숫자가 필요합니다");
            if (value.compareTo(thresholds.get(i).decimalValue()) <= 0) return i;
        }
        return thresholds.size();
    }

    private LoanRateOption singleRate(BigDecimal rate) {
        return new LoanRateOption(
                null,
                null,
                null,
                "기준금리",
                rate,
                rate,
                null);
    }

    private List<LoanRateOption> inlineRateOptions(JsonNode options) {
        if (!options.isArray() || options.isEmpty()) {
            throw new IllegalArgumentException("금리 옵션이 필요합니다");
        }
        List<LoanRateOption> result = new ArrayList<>();
        options.forEach(option -> result.add(new LoanRateOption(
                nullableText(option, "repaymentTypeCode"),
                nullableText(option, "repaymentTypeName"),
                nullableText(option, "interestRateTypeCode"),
                nullableText(option, "interestRateTypeName"),
                requiredNonNegativeDecimal(option, "minimumInterestRate"),
                requiredNonNegativeDecimal(option, "maximumInterestRate"),
                optionalDecimal(option, "averageInterestRate"))));
        return List.copyOf(result);
    }

    private List<LoanRateOptionEstimate> estimates(
            List<LoanRateOption> options,
            JsonNode model,
            LoanApplicationScenario scenario,
            BigDecimal estimatedAmount
    ) {
        Set<String> calculableRepaymentTypes = stringSet(
                model.path("calculateMonthlyInterestForRepaymentTypeCodes"));
        Set<String> variableRateTypes = stringSet(
                model.path("interestRateMayChangeForRateTypeCodes"));
        boolean requiresRequested = model.path(
                "requireRequestedLoanAmountForInterestCalculation").asBoolean(false);
        boolean rateOptionsModel = "RATE_OPTIONS".equals(model.path("type").asText());

        return options.stream().map(option -> {
            BigDecimal minimumRate = requireNonNegative(
                    option.minimumInterestRate(),
                    "최저금리");
            BigDecimal maximumRate = requireNonNegative(
                    option.maximumInterestRate(),
                    "최고금리");
            if (minimumRate.compareTo(maximumRate) > 0) {
                throw new IllegalArgumentException(
                        "최저금리는 최고금리보다 클 수 없습니다");
            }
            boolean calculable = !rateOptionsModel
                    || calculableRepaymentTypes.contains(option.repaymentTypeCode());
            if (requiresRequested && scenario.requestedLoanAmount() == null) {
                calculable = false;
            }
            return new LoanRateOptionEstimate(
                    option.repaymentTypeCode(),
                    option.repaymentTypeName(),
                    option.interestRateTypeCode(),
                    option.interestRateTypeName(),
                    minimumRate,
                    maximumRate,
                    option.averageInterestRate(),
                    calculable,
                    option.interestRateTypeCode() != null
                            && variableRateTypes.contains(option.interestRateTypeCode()),
                    calculable ? monthlyInterest(estimatedAmount, minimumRate) : null,
                    calculable ? monthlyInterest(estimatedAmount, maximumRate) : null);
        }).toList();
    }

    private BigDecimal monthlyInterest(BigDecimal amount, BigDecimal annualRate) {
        return amount.multiply(annualRate).divide(INTEREST_DIVISOR, 0, RoundingMode.HALF_UP);
    }

    private void validate(LoanCalculationContext context) {
        Objects.requireNonNull(context, "대출 계산 컨텍스트는 null일 수 없습니다");
        Objects.requireNonNull(context.applicantProfile(), "대출 신청자 정보는 null일 수 없습니다");
        Objects.requireNonNull(context.applicationScenario(), "대출 신청 시나리오는 null일 수 없습니다");
        Objects.requireNonNull(context.calculationPolicy(), "대출상품 계산 정책은 null일 수 없습니다");
        Objects.requireNonNull(context.applicationDate(), "대출 신청 예정일은 null일 수 없습니다");
        if (!supports(context.calculationPolicy().calculationType())) {
            throw new IllegalArgumentException("지원하지 않는 대출 계산 유형입니다: "
                    + context.calculationPolicy().calculationType());
        }
    }

    private JsonNode requiredObject(JsonNode parent, String field) {
        JsonNode node = parent.path(field);
        if (!node.isObject()) throw new IllegalArgumentException(field + "에는 객체가 필요합니다");
        return node;
    }

    private String requiredText(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isTextual() || value.textValue().isBlank()) {
            throw new IllegalArgumentException(field + "에는 문자열 값이 필요합니다");
        }
        return value.textValue();
    }

    private String nullableText(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isTextual() ? value.textValue() : null;
    }

    private BigDecimal requiredNonNegativeDecimal(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isNumber()) throw new IllegalArgumentException(field + "에는 숫자 값이 필요합니다");
        return requireNonNegative(value.decimalValue(), field);
    }

    private BigDecimal optionalDecimal(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isNumber() ? value.decimalValue() : null;
    }

    private BigDecimal requireNonNegative(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(field + "은 0 이상이어야 합니다");
        }
        return value;
    }

    private Set<String> stringSet(JsonNode node) {
        if (node.isMissingNode()) return Set.of();
        if (!node.isArray()) throw new IllegalArgumentException("문자열 배열이 필요합니다");
        Set<String> result = new HashSet<>();
        node.forEach(item -> {
            if (!item.isTextual()) throw new IllegalArgumentException("문자열 배열이 필요합니다");
            result.add(item.textValue());
        });
        return Set.copyOf(result);
    }

    private List<String> stringList(JsonNode node, String fieldName) {
        if (node.isMissingNode() || node.isNull()) return List.of();
        if (!node.isArray()) throw new IllegalArgumentException(fieldName + "에는 문자열 배열이 필요합니다");
        List<String> result = new ArrayList<>();
        node.forEach(item -> {
            if (!item.isTextual()) throw new IllegalArgumentException(fieldName + "에는 문자열 배열이 필요합니다");
            result.add(item.textValue());
        });
        return List.copyOf(result);
    }
}
