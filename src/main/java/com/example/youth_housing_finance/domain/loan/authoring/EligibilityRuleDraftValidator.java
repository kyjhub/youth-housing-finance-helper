package com.example.youth_housing_finance.domain.loan.authoring;

import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityFieldDefinition;
import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleLanguageRegistry;
import com.example.youth_housing_finance.domain.loan.eligibility.FieldScope;
import com.example.youth_housing_finance.domain.loan.eligibility.JsonLoanEligibilityEvaluator;
import com.example.youth_housing_finance.domain.loan.model.EligibilityRuleSet;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * AI가 생성한 자격요건 규칙 초안을 결정적으로 검증한다.
 * 1) 구조 검증(노드 타입, children 구성, 최상위 APPLICANT 카테고리)
 * 2) 의미 검증(필드 존재, 필드별 허용 연산자, expectedValue 형태/enum 값 실재 여부, category 범위와 필드 scope 일치 여부)
 * 3) cautionText 존재 여부
 * 4) 신청자·시나리오 모두 null인 합성 값으로 실제 {@link JsonLoanEligibilityEvaluator}에 실행해보는 smoke 검증
 */
@Component
@RequiredArgsConstructor
public class EligibilityRuleDraftValidator {

    private static final Set<String> NODE_TYPES = Set.of("ALL_OF", "ANY_OF", "NOT", "CONDITION");
    private static final String APPLICANT_CATEGORY = "APPLICANT";
    private static final String TARGET_HOUSE_CATEGORY = "TARGET_HOUSE";

    private final EligibilityRuleLanguageRegistry registry;
    private final JsonLoanEligibilityEvaluator evaluator;

    public List<String> validate(JsonNode ruleDefinition, String cautionText) {
        List<String> errors = new ArrayList<>();

        if (cautionText == null || cautionText.isBlank()) {
            errors.add("cautionText가 비어 있습니다");
        }

        if (ruleDefinition == null || !ruleDefinition.isObject()) {
            errors.add("규칙 정의가 비어 있거나 객체가 아닙니다");
            return errors;
        }

        validateStructure(ruleDefinition, errors, true, null);
        if (!errors.isEmpty()) {
            return errors;
        }

        smokeExecute(ruleDefinition, errors);
        return errors;
    }

    private void validateStructure(JsonNode node, List<String> errors, boolean isRoot, FieldScope inheritedScope) {
        String type = textOrNull(node, "type");
        if (type == null || !NODE_TYPES.contains(type)) {
            errors.add("지원하지 않는 노드 타입입니다: " + type);
            return;
        }

        if (isRoot) {
            long applicantCategoryCount = countApplicantCategoryChildren(node);
            if (applicantCategoryCount != 1) {
                errors.add("최상위 규칙에는 category가 APPLICANT인 자식이 정확히 1개 있어야 합니다 (실제: "
                        + applicantCategoryCount + "개)");
            }
        }

        FieldScope scope = resolveScope(node, inheritedScope);

        switch (type) {
            case "CONDITION" -> validateCondition(node, scope, errors);
            case "NOT" -> {
                JsonNode children = node.path("children");
                if (!children.isArray() || children.size() != 1) {
                    errors.add("NOT 노드는 자식을 정확히 1개 가져야 합니다");
                } else {
                    validateStructure(children.get(0), errors, false, scope);
                }
            }
            default -> {
                JsonNode children = node.path("children");
                if (!children.isArray() || children.isEmpty()) {
                    errors.add(type + " 노드는 자식을 1개 이상 가져야 합니다");
                } else {
                    for (JsonNode child : children) {
                        validateStructure(child, errors, false, scope);
                    }
                }
            }
        }
    }

    /**
     * category가 "APPLICANT"/"TARGET_HOUSE"인 노드를 만나면 그 서브트리의 범위를 그 값으로 고정하고,
     * 그 외(중첩된 다른 category나 category 없음)에는 부모로부터 물려받은 범위를 그대로 유지한다.
     */
    private FieldScope resolveScope(JsonNode node, FieldScope inheritedScope) {
        String category = textOrNull(node, "category");
        if (APPLICANT_CATEGORY.equals(category)) {
            return FieldScope.APPLICANT;
        }
        if (TARGET_HOUSE_CATEGORY.equals(category)) {
            return FieldScope.TARGET_HOUSE;
        }
        return inheritedScope;
    }

    private long countApplicantCategoryChildren(JsonNode root) {
        JsonNode children = root.path("children");
        if (!children.isArray()) {
            return 0;
        }
        long count = 0;
        for (JsonNode child : children) {
            if (APPLICANT_CATEGORY.equals(textOrNull(child, "category"))) {
                count++;
            }
        }
        return count;
    }

    private void validateCondition(JsonNode node, FieldScope scope, List<String> errors) {
        String field = textOrNull(node, "field");
        String operator = textOrNull(node, "operator");
        JsonNode expectedValue = node.get("expectedValue");

        if (field == null) {
            errors.add("CONDITION 노드에 field가 없습니다");
            return;
        }

        EligibilityFieldDefinition definition;
        try {
            definition = registry.fieldDefinition(field);
        } catch (IllegalArgumentException e) {
            errors.add("알 수 없는 필드입니다: " + field);
            return;
        }

        if (scope != null && definition.scope() != scope) {
            errors.add(field + ": " + scope + " 조건 묶음 안에 " + definition.scope() + " 범위의 필드가 있습니다");
        }

        if (operator == null) {
            errors.add(field + ": operator가 없습니다");
            return;
        }
        if (!definition.allowedOperators().contains(operator)) {
            errors.add(field + ": 허용되지 않는 연산자입니다 (" + operator + ")");
            return;
        }
        if (expectedValue == null || expectedValue.isNull()) {
            errors.add(field + ": expectedValue가 없습니다");
            return;
        }

        validateExpectedValueShape(definition, operator, expectedValue, errors);
    }

    private void validateExpectedValueShape(
            EligibilityFieldDefinition definition,
            String operator,
            JsonNode expectedValue,
            List<String> errors
    ) {
        if ("BETWEEN".equals(operator)) {
            if (!expectedValue.isObject() || expectedValue.get("min") == null || expectedValue.get("max") == null) {
                errors.add(definition.field() + ": BETWEEN에는 min/max를 가진 객체가 필요합니다");
            }
            return;
        }
        if ("WITHIN_YEARS".equals(operator)) {
            if (!expectedValue.canConvertToInt()) {
                errors.add(definition.field() + ": WITHIN_YEARS에는 정수가 필요합니다");
            }
            return;
        }
        if ("IN".equals(operator)) {
            if (!expectedValue.isArray()) {
                errors.add(definition.field() + ": IN에는 배열이 필요합니다");
                return;
            }
            for (JsonNode candidate : expectedValue) {
                validateScalarValue(definition, candidate, errors);
            }
            return;
        }
        validateScalarValue(definition, expectedValue, errors);
    }

    private void validateScalarValue(EligibilityFieldDefinition definition, JsonNode value, List<String> errors) {
        switch (definition.valueType()) {
            case NUMBER -> {
                if (!value.isNumber()) {
                    errors.add(definition.field() + ": 숫자 값이 필요합니다");
                }
            }
            case BOOLEAN -> {
                if (!value.isBoolean()) {
                    errors.add(definition.field() + ": boolean 값이 필요합니다");
                }
            }
            case DATE -> {
                if (!value.isTextual()) {
                    errors.add(definition.field() + ": 날짜 문자열 값이 필요합니다");
                } else {
                    try {
                        LocalDate.parse(value.textValue());
                    } catch (RuntimeException e) {
                        errors.add(definition.field() + ": 잘못된 날짜 형식입니다: " + value.textValue());
                    }
                }
            }
            case ENUM -> {
                if (!value.isTextual() || !isValidEnumConstant(definition.enumType(), value.textValue())) {
                    errors.add(definition.field() + ": 유효하지 않은 값입니다: " + value.asText());
                }
            }
            case STRING -> {
                if (!value.isTextual()) {
                    errors.add(definition.field() + ": 문자열 값이 필요합니다");
                }
            }
        }
    }

    private boolean isValidEnumConstant(Class<? extends Enum<?>> enumType, String value) {
        for (Enum<?> constant : enumType.getEnumConstants()) {
            if (constant.name().equals(value)) {
                return true;
            }
        }
        return false;
    }

    private void smokeExecute(JsonNode ruleDefinition, List<String> errors) {
        EligibilityRuleSet ruleSet = new EligibilityRuleSet(
                "smoke-test", "smoke-test", 0, Set.of(), ruleDefinition, "smoke-test");
        LoanApplicantProfile applicant = new LoanApplicantProfile(
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null);
        LocalDate today = LocalDate.now();

        try {
            evaluator.evaluate(applicant, ruleSet, today);
        } catch (RuntimeException e) {
            errors.add("신청자 조건 실행 검증 실패: " + e.getMessage());
        }

        LoanApplicationScenario scenario = new LoanApplicationScenario(
                null, null, null, null, null, null, null, null, null, null, null, null, null);
        try {
            evaluator.evaluate(applicant, scenario, ruleSet, today);
        } catch (RuntimeException e) {
            errors.add("신청자+대상주택 조건 실행 검증 실패: " + e.getMessage());
        }
    }

    private String textOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isTextual() ? value.textValue() : null;
    }
}
