package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 *
 */
@Component
public class JsonSingleLoanLimitPolicyEvaluator {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    public LoanLimitEvaluation evaluate(
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario,
            JsonNode parameters,
            LocalDate applicationDate
    )
    {
        Objects.requireNonNull(applicant, "대출 신청자 정보는 null일 수 없습니다");
        Objects.requireNonNull(scenario, "대출 신청 시나리오는 null일 수 없습니다");
        Objects.requireNonNull(parameters, "계산 정책 값은 null일 수 없습니다");
        Objects.requireNonNull(applicationDate, "대출 신청 예정일은 null일 수 없습니다");

        EvaluationContext context = new EvaluationContext(
                applicant,
                scenario,
                applicationDate);

        // 이자액을 최소/최대 범위로 알려주는 계산정책
        JsonNode rangePolicy = parameters.path("loanLimitRangePolicy");
        if (rangePolicy.isObject()) {
            validateRequiredFields(rangePolicy.path("requiredFields"), context);
            BigDecimal lower = won(evaluateExpression(
                    requiredObject(rangePolicy, "referenceLowerLimit"),
                    context));
            BigDecimal upper = won(evaluateExpression(
                    requiredObject(rangePolicy, "estimatedUpperLimit"),
                    context));
            if (lower.compareTo(upper) > 0) {
                lower = upper;
            }
            return result(lower, upper, scenario.requestedLoanAmount());
        }

        // 이자액을 최대값만 알려주는 계산정책
        JsonNode policy = requiredObject(parameters, "loanLimitPolicy");
        context.loanLimitPolicy = policy;
        validateRequiredFields(policy.path("requiredFields"), context);
        selectHouseholdType(policy, context);
        selectMaximumAmount(policy, context);

        JsonNode rule = policy.has("rule")
                ? policy.path("rule")
                : policy.path("contractRules")
                        .path(Objects.requireNonNull(
                                scenario.contractType(),
                                "계약 유형은 null일 수 없습니다").name());
        if (!rule.isObject()) {
            throw new IllegalArgumentException(
                    "계약 유형에 해당하는 대출한도 정책이 없습니다: "
                            + scenario.contractType());
        }
        validateRequiredFields(rule.path("requiredFields"), context);
        BigDecimal upper = won(evaluateExpression(rule, context));

        JsonNode minimumNode = policy.path("minimumEligibleLoanAmount");
        BigDecimal lower = minimumNode.isNumber()
                ? nonNegative(minimumNode.decimalValue(), "최소 실행금액")
                : null;
        if (lower != null && upper.compareTo(lower) < 0) {
            throw new IllegalArgumentException(
                    "예상 대출한도가 상품의 최소 실행금액보다 작습니다");
        }
        if (lower != null && scenario.requestedLoanAmount() != null
                && scenario.requestedLoanAmount().compareTo(lower) < 0) {
            throw new IllegalArgumentException(
                    "희망 대출금액이 상품의 최소 실행금액보다 작습니다");
        }
        return result(lower, upper, scenario.requestedLoanAmount());
    }

    private LoanLimitEvaluation result(BigDecimal lower, BigDecimal upper, BigDecimal requested)
    {
        BigDecimal amount = requested == null
                ? upper
                : won(min(nonNegative(requested, "희망 대출금액"), upper));
        return new LoanLimitEvaluation(lower, upper, amount);
    }

    private void selectMaximumAmount(JsonNode policy, EvaluationContext context) {
        JsonNode rules = policy.path("maximumAmountRules");
        if (rules.isMissingNode()) {
            return;
        }
        if (!rules.isArray() || rules.isEmpty()) {
            throw new IllegalArgumentException("maximumAmountRules에는 규칙 배열이 필요합니다");
        }
        for (JsonNode rule : rules) {
            if (rule.path("default").asBoolean(false)
                    || evaluateCondition(rule.path("when"), context)) {
                context.maximumLoanAmount = requiredNonNegativeDecimal(rule, "amount");
                return;
            }
        }
        throw new IllegalArgumentException("신청자에게 적용할 최대 대출금액 규칙이 없습니다");
    }

    private void selectHouseholdType(JsonNode policy, EvaluationContext context) {
        JsonNode rules = policy.path("householdTypeRules");
        if (rules.isMissingNode()) {
            return;
        }
        for (JsonNode rule : rules) {
            if (rule.path("default").asBoolean(false)
                    || evaluateCondition(rule.path("when"), context)) {
                context.householdType = requiredText(rule, "householdType");
                return;
            }
        }
        throw new IllegalArgumentException("신청자에게 적용할 가구 유형 규칙이 없습니다");
    }

    private BigDecimal evaluateExpression(JsonNode expression, EvaluationContext context) {
        if (expression.hasNonNull("operator")) {
            String operator = requiredText(expression, "operator");
            JsonNode operands = expression.path("operands");
            if (!operands.isArray() || operands.isEmpty()) {
                throw new IllegalArgumentException(operator + " 연산에는 피연산자가 필요합니다");
            }
            List<BigDecimal> values = new ArrayList<>();
            operands.forEach(node -> values.add(evaluateExpression(node, context)));
            return switch (operator) {
                case "MIN" -> values.stream().min(BigDecimal::compareTo).orElseThrow();
                case "ADD", "SUM" -> values.stream().reduce(ZERO, BigDecimal::add);
                default -> throw new IllegalArgumentException("지원하지 않는 계산 연산자입니다: " + operator);
            };
        }

        String type = requiredText(expression, "type");
        return switch (type) {
            case "FIELD" -> numericField(requiredText(expression, "field"), context);
            case "FIXED_AMOUNT" -> requiredNonNegativeDecimal(expression, "amount");
            case "MAXIMUM_LOAN_AMOUNT" -> Objects.requireNonNull(
                    context.maximumLoanAmount,
                    "최대 대출금액 규칙의 계산 결과가 필요합니다");
            case "REGIONAL_MAXIMUM_AMOUNT" -> regionalMaximum(context, false);
            case "HOUSEHOLD_REGIONAL_MAXIMUM_AMOUNT" -> regionalMaximum(context, true);
            case "MULTIPLY" -> multiply(expression, context);
            default -> throw new IllegalArgumentException("지원하지 않는 계산 피연산자입니다: " + type);
        };
    }

    private BigDecimal multiply(JsonNode expression, EvaluationContext context) {
        BigDecimal value;
        if (expression.hasNonNull("field")) {
            value = numericField(requiredText(expression, "field"), context);
        } else if (expression.hasNonNull("constant")) {
            value = constant(requiredText(expression, "constant"), context);
        } else {
            throw new IllegalArgumentException("MULTIPLY 연산에는 field 또는 constant가 필요합니다");
        }

        BigDecimal factor;
        if (expression.hasNonNull("factor")) {
            factor = requiredNonNegativeDecimal(expression, "factor");
        } else {
            String reference = requiredText(expression, "factorReference");
            factor = "HOUSEHOLD_FUNDING_RATIO".equals(reference)
                    ? householdFundingRatio(context)
                    : constant(reference, context);
        }
        return value.multiply(factor);
    }

    private BigDecimal regionalMaximum(EvaluationContext context, boolean byHouseholdType) {
        String region = isMetropolitan(context.scenario) ? "METROPOLITAN" : "NON_METROPOLITAN";
        JsonNode node = byHouseholdType
                ? context.loanLimitPolicy.path("regionalMaximumAmountsByHouseholdType")
                        .path(Objects.requireNonNull(context.householdType, "가구 유형이 필요합니다"))
                        .path(region)
                : context.loanLimitPolicy.path("regionalMaximumAmounts").path(region);
        if (!node.isNumber()) {
            throw new IllegalArgumentException("지역별 최대 대출금액이 필요합니다: " + region);
        }
        return nonNegative(node.decimalValue(), "지역별 최대 대출금액");
    }

    private BigDecimal householdFundingRatio(EvaluationContext context) {
        JsonNode node = context.loanLimitPolicy.path("fundingRatiosByHouseholdType")
                .path(Objects.requireNonNull(context.householdType, "가구 유형이 필요합니다"));
        if (!node.isNumber()) {
            throw new IllegalArgumentException("가구 유형별 대출비율이 필요합니다");
        }
        return nonNegative(node.decimalValue(), "가구 유형별 대출비율");
    }

    private BigDecimal constant(String name, EvaluationContext context) {
        JsonNode node = context.loanLimitPolicy.path("constants").path(name);
        if (!node.isNumber()) {
            throw new IllegalArgumentException("계산 상수가 필요합니다: " + name);
        }
        return nonNegative(node.decimalValue(), "계산 상수 " + name);
    }

    private boolean evaluateCondition(JsonNode condition, EvaluationContext context) {
        if (!condition.isObject()) {
            return false;
        }
        String operator = requiredText(condition, "operator");
        if ("ALL_OF".equals(operator) || "ANY_OF".equals(operator)) {
            JsonNode conditions = condition.path("conditions");
            if (!conditions.isArray() || conditions.isEmpty()) {
                throw new IllegalArgumentException(operator + " 조건에는 하위 조건이 필요합니다");
            }
            if ("ALL_OF".equals(operator)) {
                for (JsonNode child : conditions) {
                    if (!evaluateCondition(child, context)) {
                        return false;
                    }
                }
                return true;
            }
            for (JsonNode child : conditions) {
                if (evaluateCondition(child, context)) {
                    return true;
                }
            }
            return false;
        }

        Object actual = field(requiredText(condition, "field"), context);
        return switch (operator) {
            case "EQ" -> compare(actual, jsonValue(condition.path("value"))) == 0;
            case "LT" -> compare(actual, jsonValue(condition.path("value"))) < 0;
            case "LTE" -> compare(actual, jsonValue(condition.path("value"))) <= 0;
            case "GT" -> compare(actual, jsonValue(condition.path("value"))) > 0;
            case "GTE" -> compare(actual, jsonValue(condition.path("value"))) >= 0;
            case "BETWEEN" -> compare(actual, jsonValue(condition.path("minimum"))) >= 0
                    && compare(actual, jsonValue(condition.path("maximum"))) <= 0;
            case "IN" -> contains(condition.path("values"), actual);
            default -> throw new IllegalArgumentException("지원하지 않는 조건 연산자입니다: " + operator);
        };
    }

    private boolean contains(JsonNode values, Object actual) {
        if (!values.isArray()) {
            throw new IllegalArgumentException("IN 조건에는 values 배열이 필요합니다");
        }
        for (JsonNode value : values) {
            if (compare(actual, jsonValue(value)) == 0) {
                return true;
            }
        }
        return false;
    }

    private int compare(Object actual, Object expected) {
        if (actual == null || expected == null) {
            throw new IllegalArgumentException("계산 조건에 필요한 값이 없습니다");
        }
        if (actual instanceof Number || expected instanceof BigDecimal) {
            return new BigDecimal(actual.toString()).compareTo(new BigDecimal(expected.toString()));
        }
        return actual.toString().compareTo(expected.toString());
    }

    private Object jsonValue(JsonNode node) {
        if (node.isNumber()) return node.decimalValue();
        if (node.isBoolean()) return node.booleanValue();
        if (node.isTextual()) return node.textValue();
        throw new IllegalArgumentException("조건 비교값의 형식이 올바르지 않습니다");
    }

    private Object field(String name, EvaluationContext context) {
        return switch (name) {
            case "AGE" -> context.applicant.ageAt(context.applicationDate);
            case "IS_SINGLE_HOUSEHOLD_HEAD" -> context.applicant.singleHouseholdHead();
            case "MARITAL_STATUS" -> context.applicant.maritalStatus();
            case "MARRIAGE_DURATION_MONTHS" -> context.applicant.marriageDurationMonths();
            case "CHILD_COUNT" -> context.applicant.childCount();
            case "OWNED_HOME_COUNT" -> context.applicant.ownedHomes() == null
                    ? null : context.applicant.ownedHomes().size();
            case "ANNUAL_INCOME" -> context.applicant.annualIncome();
            case "IS_DUAL_INCOME_HOUSEHOLD" -> context.applicant.dualIncomeHousehold();
            case "TARGET_HOUSE_IS_METROPOLITAN" -> isMetropolitan(context.scenario);
            case "TARGET_HOUSE_DEPOSIT" -> context.scenario.deposit();
            case "TARGET_HOUSE_MONTHLY_RENT" -> context.scenario.monthlyRent();
            case "DEPOSIT_INCREASE_AMOUNT" -> context.scenario.depositIncreaseAmount();
            default -> throw new IllegalArgumentException("지원하지 않는 계산 필드입니다: " + name);
        };
    }

    private BigDecimal numericField(String name, EvaluationContext context) {
        Object value = field(name, context);
        if (!(value instanceof Number)) {
            throw new IllegalArgumentException(fieldLabel(name) + " 숫자 값이 필요합니다");
        }
        return nonNegative(new BigDecimal(value.toString()), fieldLabel(name));
    }

    private boolean isMetropolitan(LoanApplicationScenario scenario) {
        if (scenario.desiredRegion() == null || scenario.desiredRegion().code() == null) {
            throw new IllegalArgumentException("대상주택 법정동코드가 필요합니다");
        }
        String code = scenario.desiredRegion().code();
        return code.startsWith("11") || code.startsWith("28") || code.startsWith("41");
    }

    private void validateRequiredFields(JsonNode fields, EvaluationContext context) {
        if (fields.isMissingNode()) return;
        if (!fields.isArray()) throw new IllegalArgumentException("requiredFields에는 문자열 배열이 필요합니다");
        fields.forEach(node -> {
            if (!node.isTextual()) throw new IllegalArgumentException("requiredFields에는 문자열 배열이 필요합니다");
            if (field(node.textValue(), context) == null) {
                throw new IllegalArgumentException(fieldLabel(node.textValue()) + " 값이 필요합니다");
            }
        });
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

    private BigDecimal requiredNonNegativeDecimal(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isNumber()) throw new IllegalArgumentException(field + "에는 숫자 값이 필요합니다");
        return nonNegative(value.decimalValue(), field);
    }

    private BigDecimal nonNegative(BigDecimal value, String field) {
        if (value == null || value.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(field + "은 0 이상이어야 합니다");
        }
        return value;
    }

    private BigDecimal won(BigDecimal value) {
        return value.setScale(0, RoundingMode.DOWN);
    }

    private BigDecimal min(BigDecimal first, BigDecimal second) {
        return first.compareTo(second) <= 0 ? first : second;
    }

    private String fieldLabel(String field) {
        return switch (field) {
            case "TARGET_HOUSE_DEPOSIT" -> "보증금";
            case "TARGET_HOUSE_MONTHLY_RENT" -> "월세";
            case "DEPOSIT_INCREASE_AMOUNT" -> "보증금 증액분";
            case "TARGET_HOUSE_IS_METROPOLITAN" -> "대상주택 수도권 여부";
            case "OWNED_HOME_COUNT" -> "보유주택 수";
            default -> field;
        };
    }

    public record LoanLimitEvaluation(
            BigDecimal referenceLowerLoanLimit,
            BigDecimal estimatedUpperLoanLimit,
            BigDecimal estimatedLoanAmount
    ) {
    }

    private static final class EvaluationContext {
        private final LoanApplicantProfile applicant;
        private final LoanApplicationScenario scenario;
        private final LocalDate applicationDate;
        private JsonNode loanLimitPolicy;
        private BigDecimal maximumLoanAmount;
        private String householdType;

        private EvaluationContext(
                LoanApplicantProfile applicant,
                LoanApplicationScenario scenario,
                LocalDate applicationDate
        ) {
            this.applicant = applicant;
            this.scenario = scenario;
            this.applicationDate = applicationDate;
        }
    }
}
