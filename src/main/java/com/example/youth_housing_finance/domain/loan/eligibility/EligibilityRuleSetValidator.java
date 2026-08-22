package com.example.youth_housing_finance.domain.loan.eligibility;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 손으로 작성한 자격요건 규칙 JSON이 규칙 언어에 맞는지 검사한다.
 *
 * <p>검사하지 않으면 오타는 요청 시점에야 드러난다. 평가기는 모르는 필드나 연산자를 만나면
 * {@code IllegalArgumentException}을 던지는데 추천 서비스가 이를 감싸지 않으므로
 * <b>상품 하나의 오타가 추천 API 요청 전체를 실패시킨다.</b> 게다가 그 조건이
 * {@code ANY_OF} 안에 있으면 특정 입력에서만 재현된다.</p>
 *
 * <p>범위(scope) 검사는 성격이 다르고 <b>한 방향으로만</b> 적용한다. 신청자 전용 평가는
 * {@code scenario}를 {@code null}로 두고 최상위 {@code APPLICANT} 묶음만 평가하므로,
 * 그 안에 대상주택 필드가 있으면 값이 항상 {@code null}로 풀려 판정이
 * {@code UNKNOWN}으로 주저앉는다 — 예외 없이 사전 진단이 무력화된다.</p>
 *
 * <p>반대로 {@code TARGET_HOUSE} 묶음 안의 신청자 필드는 정상이며 실제 seed가 쓰는 패턴이다.
 * "만 25세 이상이면 전용면적 85㎡까지", "자녀 2명 이상이면 보증금 4억까지"처럼 신청자 속성이
 * 주택 한도를 완화하는 규정이 있고, 이 조건은 대상주택을 입력해야 의미가 있으므로
 * 사전 진단에서 묶음째 건너뛰는 것이 맞다.</p>
 *
 * <p>그래서 seed 적재 시점에 한 번에 잡는다.</p>
 */
@Component
@RequiredArgsConstructor
public class EligibilityRuleSetValidator {

    private static final Set<String> NODE_TYPES = Set.of("ALL_OF", "ANY_OF", "NOT", "CONDITION");
    private static final String APPLICANT_CATEGORY = "APPLICANT";
    private static final String TARGET_HOUSE_CATEGORY = "TARGET_HOUSE";

    private final EligibilityRuleLanguageRegistry registry;

    /** 오류 메시지 목록을 돌려준다. 비어 있으면 통과다. */
    public List<String> validate(JsonNode ruleDefinition) {
        List<String> errors = new ArrayList<>();

        if (ruleDefinition == null || !ruleDefinition.isObject()) {
            errors.add("규칙 정의가 비어 있거나 객체가 아닙니다");
            return errors;
        }

        validateNode(ruleDefinition, errors, true, null);
        return errors;
    }

    private void validateNode(JsonNode node, List<String> errors, boolean isRoot, FieldScope inheritedScope) {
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
                    validateNode(children.get(0), errors, false, scope);
                }
            }
            default -> {
                JsonNode children = node.path("children");
                if (!children.isArray() || children.isEmpty()) {
                    errors.add(type + " 노드는 자식을 1개 이상 가져야 합니다");
                } else {
                    for (JsonNode child : children) {
                        validateNode(child, errors, false, scope);
                    }
                }
            }
        }
    }

    /**
     * category가 APPLICANT/TARGET_HOUSE인 노드를 만나면 그 서브트리의 범위를 그 값으로 고정하고,
     * 그 외(중첩된 다른 category나 category 없음)에는 부모에게 물려받은 범위를 유지한다.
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

        if (scope == FieldScope.APPLICANT && definition.scope() == FieldScope.TARGET_HOUSE) {
            errors.add(field + ": APPLICANT 조건 묶음 안에 대상주택 필드가 있습니다"
                    + " (신청자 전용 평가에서 항상 UNKNOWN이 됩니다)");
        }

        if (operator == null) {
            errors.add(field + ": operator가 없습니다");
            return;
        }
        if (!definition.valueType().allowedOperators().contains(operator)) {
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

    private String textOrNull(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        return value == null || !value.isTextual() ? null : value.textValue();
    }
}
