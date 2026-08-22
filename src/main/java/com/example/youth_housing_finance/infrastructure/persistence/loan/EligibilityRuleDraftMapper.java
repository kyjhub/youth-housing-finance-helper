package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleDraft;
import com.example.youth_housing_finance.domain.loan.authoring.UnsupportedCondition;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class EligibilityRuleDraftMapper {

    private EligibilityRuleDraftMapper() {
    }

    public static EligibilityRuleDraft toDomain(EligibilityRuleDraftEntity entity) {
        Objects.requireNonNull(entity, "대출 자격요건 규칙 초안 엔티티는 null일 수 없습니다");

        return new EligibilityRuleDraft(
                entity.getId(),
                entity.getProduct().getId(),
                entity.getSourceUrl(),
                entity.getAiModel(),
                entity.getAiRawResponse(),
                entity.getStatus(),
                entity.getRuleDefinition(),
                entity.getSupportedHousingTypes(),
                entity.getCautionText(),
                unsupportedConditionsToDomain(entity.getUnsupportedConditions()),
                entity.getValidationErrors(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getApprovedAt(),
                entity.getApprovedBy(),
                entity.getPublishedRuleSetId(),
                entity.getPublishedVersion());
    }

    public static List<UnsupportedCondition> unsupportedConditionsToDomain(JsonNode unsupportedConditions) {
        List<UnsupportedCondition> conditions = new ArrayList<>();
        if (unsupportedConditions == null || !unsupportedConditions.isArray()) {
            return conditions;
        }
        for (JsonNode node : unsupportedConditions) {
            conditions.add(new UnsupportedCondition(
                    textOrNull(node, "sourceText"),
                    textOrNull(node, "reason"),
                    textOrNull(node, "reviewType")));
        }
        return conditions;
    }

    public static JsonNode unsupportedConditionsToJson(List<UnsupportedCondition> conditions) {
        ArrayNode array = JsonNodeFactory.instance.arrayNode();
        if (conditions == null) {
            return array;
        }
        for (UnsupportedCondition condition : conditions) {
            ObjectNode node = JsonNodeFactory.instance.objectNode();
            node.put("sourceText", condition.sourceText());
            node.put("reason", condition.reason());
            node.put("reviewType", condition.reviewType());
            array.add(node);
        }
        return array;
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isTextual() ? value.textValue() : null;
    }
}
