package com.example.youth_housing_finance.domain.loan.calculation;

import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanComponentType;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTermDetail;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTerms;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class JsonLoanLimitPolicyEvaluator {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    public LoanLimitEvaluation evaluate(
            LoanApplicationScenario scenario,
            LoanProductTerms terms,
            JsonNode policy
    ) {
        Objects.requireNonNull(scenario, "대출 신청 시나리오는 null일 수 없습니다");
        Objects.requireNonNull(terms, "대출상품 상세정보는 null일 수 없습니다");
        Objects.requireNonNull(policy, "대출한도 정책은 null일 수 없습니다");

        EvaluationContext context = new EvaluationContext(
                scenario,
                terms,
                policy);

        Map<LoanComponentType, BigDecimal> componentLimits =
                evaluateComponentLimits(context);
        context.componentLimits.putAll(componentLimits);

        validate(policy.path("validations"), context);

        JsonNode totalRule = policy.path("totalLimitPolicies")
                .path(scenario.contractType().name());
        if (totalRule.isMissingNode()) {
            throw new IllegalArgumentException(
                    "계약 유형에 해당하는 전체 대출한도 정책이 없습니다: "
                            + scenario.contractType());
        }

        BigDecimal totalLimit = won(evaluateRule(
                totalRule,
                null,
                context));

        return new LoanLimitEvaluation(componentLimits, totalLimit);
    }

    private Map<LoanComponentType, BigDecimal> evaluateComponentLimits(EvaluationContext context)
    {
        JsonNode policies = context.policy.path("componentLimitPolicies");
        if (!policies.isObject()) {
            throw new IllegalArgumentException(
                    "componentLimitPolicies에는 객체가 필요합니다");
        }

        Map<LoanComponentType, BigDecimal> result =
                new EnumMap<>(LoanComponentType.class);
        Iterator<Map.Entry<String, JsonNode>> fields =
                policies.properties().iterator();

        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            LoanComponentType componentType;
            try {
                componentType = LoanComponentType.valueOf(entry.getKey());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(
                        "지원하지 않는 대출 구성요소입니다: "
                                + entry.getKey(),
                        e);
            }

            JsonNode componentPolicy = entry.getValue();
            JsonNode rule = componentPolicy.has("rule")
                    ? componentPolicy.path("rule")
                    : componentPolicy.path("contractRules")
                            .path(context.scenario.contractType().name());
            if (rule.isMissingNode()) {
                throw new IllegalArgumentException(
                        componentType
                                + "에 해당하는 대출한도 정책이 없습니다");
            }

            result.put(
                    componentType,
                    won(evaluateRule(rule, componentType, context)));
        }

        return Map.copyOf(result);
    }

    private BigDecimal evaluateRule(
            JsonNode rule,
            LoanComponentType componentType,
            EvaluationContext context
    )
    {
        validateRequiredFields(rule.path("requiredFields"), context);
        return evaluateExpression(rule, componentType, context);
    }

    private BigDecimal evaluateExpression(
            JsonNode expression,
            LoanComponentType componentType,
            EvaluationContext context
    )
    {
        if (expression.hasNonNull("operator")) {
            return evaluateOperator(expression, componentType, context);
        }

        String type = requiredText(expression, "type");
        return switch (type) {
            case "FIELD" -> fieldValue(
                    requiredText(expression, "field"),
                    context);
            case "MULTIPLY" -> multiply(expression, context);
            case "COMPONENT_ADVERTISED_MAXIMUM" ->
                    advertisedMaximum(componentType, context);
            case "SUM_OF_COMPONENT_LIMITS" ->
                    sum(context.componentLimits.values());
            case "COMPONENT_LIMIT" -> componentLimit(
                    requiredText(expression, "componentType"),
                    context);
            case "FIXED_AMOUNT" ->
                    requiredNonNegativeDecimal(expression, "amount");
            default -> throw new IllegalArgumentException(
                    "지원하지 않는 계산 피연산자입니다: " + type);
        };
    }

    private BigDecimal evaluateOperator(JsonNode expression, LoanComponentType componentType, EvaluationContext context)
    {
        String operator = requiredText(expression, "operator");
        JsonNode operands = expression.path("operands");
        if (!operands.isArray() || operands.isEmpty()) {
            throw new IllegalArgumentException(
                    operator + " 연산에는 하나 이상의 피연산자가 필요합니다");
        }

        List<BigDecimal> values = values(operands, componentType, context);
        return switch (operator) {
            case "ADD", "SUM" -> sum(values);
            case "MIN" -> values.stream()
                    .min(BigDecimal::compareTo)
                    .orElseThrow();
            default -> throw new IllegalArgumentException(
                    "지원하지 않는 계산 연산자입니다: " + operator);
        };
    }

    private List<BigDecimal> values(JsonNode operands, LoanComponentType componentType, EvaluationContext context)
    {
        return iterable(operands).stream()
                .map(operand -> evaluateExpression(
                        operand,
                        componentType,
                        context))
                .toList();
    }

    private BigDecimal multiply(JsonNode expression, EvaluationContext context)
    {
        BigDecimal multiplicand;
        if (expression.hasNonNull("field")) {
            multiplicand = fieldValue(
                    requiredText(expression, "field"),
                    context);
        } else if (expression.hasNonNull("constant")) {
            multiplicand = constantValue(
                    requiredText(expression, "constant"),
                    context);
        } else {
            throw new IllegalArgumentException(
                    "MULTIPLY 연산에는 field 또는 constant가 필요합니다");
        }

        BigDecimal factor;
        if (expression.hasNonNull("factor")) {
            factor = requiredNonNegativeDecimal(expression, "factor");
        } else if (expression.hasNonNull("factorReference")) {
            factor = constantValue(
                    requiredText(expression, "factorReference"),
                    context);
        } else {
            throw new IllegalArgumentException(
                    "MULTIPLY 연산에는 factor 또는 factorReference가 필요합니다");
        }

        return multiplicand.multiply(factor);
    }

    private BigDecimal fieldValue(String field, EvaluationContext context)
    {
        if (context.derivedValues.containsKey(field)) {
            return context.derivedValues.get(field);
        }

        JsonNode derivedDefinition =
                context.policy.path("derivedValues").path(field);
        if (!derivedDefinition.isMissingNode()) {
            BigDecimal value = evaluateExpression(
                    derivedDefinition,
                    null,
                    context);
            context.derivedValues.put(field, value);
            return value;
        }

        BigDecimal value = switch (field) {
            case "TARGET_HOUSE_DEPOSIT" -> context.scenario.deposit();
            case "TARGET_HOUSE_MONTHLY_RENT" ->
                    context.scenario.monthlyRent();
            case "DEPOSIT_INCREASE_AMOUNT" ->
                    context.scenario.depositIncreaseAmount();
            default -> throw new IllegalArgumentException(
                    "지원하지 않는 계산 필드입니다: " + field);
        };

        if (value == null) {
            throw new IllegalArgumentException(
                    fieldLabel(field) + " 값이 필요합니다");
        }
        if (value.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(
                    fieldLabel(field) + " 값은 0 이상이어야 합니다");
        }
        return value;
    }

    private String fieldLabel(String field) {
        return switch (field) {
            case "TARGET_HOUSE_DEPOSIT" -> "보증금";
            case "TARGET_HOUSE_MONTHLY_RENT" -> "월세";
            case "DEPOSIT_INCREASE_AMOUNT" -> "보증금 증액분";
            default -> field;
        };
    }

    private BigDecimal constantValue(String name, EvaluationContext context)
    {
        JsonNode value = context.policy.path("constants").path(name);
        if (!value.isNumber()
                || value.decimalValue().compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(
                    "0 이상의 계산 상수가 필요합니다: " + name);
        }
        return value.decimalValue();
    }

    private BigDecimal advertisedMaximum(LoanComponentType componentType, EvaluationContext context)
    {
        if (componentType == null) {
            throw new IllegalArgumentException(
                    "공개 최대한도 계산에는 대출 구성요소가 필요합니다");
        }

        LoanProductTermDetail detail = context.terms.details().stream()
                .filter(item -> item.componentType() == componentType)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        componentType + " 상세정보가 필요합니다"));
        Long amount = Objects.requireNonNull(
                detail.advertisedMaximumLoanAmount(),
                componentType + " 공개 최대한도가 필요합니다");
        return BigDecimal.valueOf(amount);
    }

    private BigDecimal componentLimit(String componentTypeValue, EvaluationContext context)
    {
        LoanComponentType componentType;
        try {
            componentType =
                    LoanComponentType.valueOf(componentTypeValue);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "지원하지 않는 대출 구성요소입니다: "
                            + componentTypeValue,
                    e);
        }

        BigDecimal value = context.componentLimits.get(componentType);
        if (value == null) {
            throw new IllegalArgumentException(
                    componentType + " 대출한도가 계산되지 않았습니다");
        }
        return value;
    }

    private void validateRequiredFields(JsonNode requiredFields, EvaluationContext context)
    {
        if (requiredFields.isMissingNode()) {
            return;
        }
        if (!requiredFields.isArray()) {
            throw new IllegalArgumentException(
                    "requiredFields에는 문자열 배열이 필요합니다");
        }
        requiredFields.forEach(field -> {
            if (!field.isTextual()) {
                throw new IllegalArgumentException(
                        "requiredFields에는 문자열 배열이 필요합니다");
            }
            fieldValue(field.textValue(), context);
        });
    }

    private void validate(JsonNode validations, EvaluationContext context)
    {
        if (validations.isMissingNode()) {
            return;
        }
        if (!validations.isArray()) {
            throw new IllegalArgumentException(
                    "validations에는 배열이 필요합니다");
        }

        validations.forEach(validation -> {
            if (!appliesToContractType(validation, context)) {
                return;
            }

            String operator = requiredText(validation, "operator");
            BigDecimal left = fieldValue(
                    requiredText(validation, "leftField"),
                    context);
            BigDecimal right = fieldValue(
                    requiredText(validation, "rightField"),
                    context);

            boolean valid = switch (operator) {
                case "LTE" -> left.compareTo(right) <= 0;
                default -> throw new IllegalArgumentException(
                        "지원하지 않는 검증 연산자입니다: " + operator);
            };
            if (!valid) {
                throw new IllegalArgumentException(
                        requiredText(validation, "message"));
            }
        });
    }

    private boolean appliesToContractType(JsonNode validation, EvaluationContext context)
    {
        JsonNode contractTypes = validation.path("contractTypes");
        if (contractTypes.isMissingNode()) {
            return true;
        }
        if (!contractTypes.isArray()) {
            throw new IllegalArgumentException(
                    "contractTypes에는 문자열 배열이 필요합니다");
        }

        return iterable(contractTypes).stream()
                .anyMatch(value -> value.isTextual()
                        && value.textValue().equals(
                                context.scenario.contractType().name()));
    }

    private String requiredText(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isTextual() || value.textValue().isBlank()) {
            throw new IllegalArgumentException(
                    field + "에는 문자열이 필요합니다");
        }
        return value.textValue();
    }

    private BigDecimal requiredNonNegativeDecimal(JsonNode node, String field)
    {
        JsonNode value = node.path(field);
        if (!value.isNumber()
                || value.decimalValue().compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(
                    field + "에는 0 이상의 숫자가 필요합니다");
        }
        return value.decimalValue();
    }

    private List<JsonNode> iterable(JsonNode array) {
        return java.util.stream.StreamSupport.stream(
                        array.spliterator(),
                        false)
                .toList();
    }

    private BigDecimal sum(Iterable<BigDecimal> values) {
        BigDecimal result = ZERO;
        for (BigDecimal value : values) {
            result = result.add(value);
        }
        return result;
    }

    private BigDecimal won(BigDecimal value)
    {
        return value.setScale(0, RoundingMode.DOWN);
    }

    public record LoanLimitEvaluation(Map<LoanComponentType, BigDecimal> componentLimits, BigDecimal totalLimit)
    {
        public LoanLimitEvaluation {
            componentLimits = Map.copyOf(componentLimits);
        }
    }

    private static final class EvaluationContext
    {
        private final LoanApplicationScenario scenario;
        private final LoanProductTerms terms;
        private final JsonNode policy;
        private final Map<String, BigDecimal> derivedValues =
                new HashMap<>();
        private final Map<LoanComponentType, BigDecimal> componentLimits =
                new EnumMap<>(LoanComponentType.class);

        private EvaluationContext(LoanApplicationScenario scenario, LoanProductTerms terms, JsonNode policy)
        {
            this.scenario = scenario;
            this.terms = terms;
            this.policy = policy;
        }
    }
}
