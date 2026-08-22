package com.example.youth_housing_finance.infrastructure.external.loaneligibility;

import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleExtractionResult;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleExtractor;
import com.example.youth_housing_finance.domain.loan.authoring.UnsupportedCondition;
import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleLanguageRegistry;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.example.youth_housing_finance.infrastructure.external.claude.dto.ClaudeMessageRequest;
import com.example.youth_housing_finance.infrastructure.external.loaneligibility.dto.EligibilityExtractionToolInput;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Slf4j
public class ClaudeEligibilityRuleExtractor implements EligibilityRuleExtractor {

    private static final String ENDPOINT = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final String TOOL_NAME = "report_eligibility_rules";
    private static final int MAX_TOKENS = 8_000;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public ClaudeEligibilityRuleExtractor(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${app.claude.api-key:}") String apiKey,
            @Value("${app.claude.eligibility-extraction-model:claude-sonnet-5}") String model
    ) {
        this.restClient = restClientBuilder.build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public EligibilityRuleExtractionResult extract(String officialUrl, EligibilityRuleLanguageRegistry registry) {
        validateConfiguration();

        JsonNode response = restClient.post()
                .uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .header("x-api-key", apiKey)
                .header("anthropic-version", ANTHROPIC_VERSION)
                .body(createRequest(officialUrl, registry))
                .retrieve()
                .body(JsonNode.class);

        if (response == null) {
            throw new IllegalStateException("Claude API가 빈 응답을 반환했습니다");
        }
        if ("pause_turn".equals(response.path("stop_reason").asText())) {
            throw new IllegalStateException(
                    "공식 페이지 조회가 너무 복잡해 한 번의 요청으로 끝나지 않았습니다(stop_reason=pause_turn): " + officialUrl);
        }

        return toExtractionResult(response);
    }

    private ClaudeMessageRequest createRequest(String officialUrl, EligibilityRuleLanguageRegistry registry) {
        return new ClaudeMessageRequest(
                model,
                MAX_TOKENS,
                EligibilityRuleExtractionPrompt.systemPrompt(registry),
                List.of(new ClaudeMessageRequest.Message("user", EligibilityRuleExtractionPrompt.userMessage(officialUrl))),
                List.of(
                        webFetchTool(),
                        new ClaudeMessageRequest.Tool(
                                TOOL_NAME,
                                "대출상품 공식 페이지에서 추출한 자격요건 규칙 초안을 보고합니다.",
                                toolInputSchema())),
                new ClaudeMessageRequest.ToolChoice("auto", null)
        );
    }

    private Map<String, Object> webFetchTool() {
        return Map.of(
                "type", "web_fetch_20260209",
                "name", "web_fetch"
        );
    }

    private Map<String, Object> toolInputSchema() {
        Map<String, Object> unsupportedConditionSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "sourceText", Map.of("type", "string"),
                        "reason", Map.of("type", "string"),
                        "reviewType", Map.of("type", "string")
                ),
                "required", List.of("sourceText", "reason", "reviewType"),
                "additionalProperties", false
        );
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "ruleDefinition", Map.of(
                                "type", "object",
                                "description", "ALL_OF/ANY_OF/NOT/CONDITION 노드로 구성된 자격요건 규칙 트리"
                        ),
                        "supportedHousingTypes", Map.of(
                                "type", "array",
                                "items", Map.of("type", "string", "enum", List.of("JEONSE", "WOLSE"))
                        ),
                        "cautionText", Map.of("type", "string"),
                        "unsupportedConditions", Map.of(
                                "type", "array",
                                "items", unsupportedConditionSchema
                        )
                ),
                "required", List.of("ruleDefinition", "supportedHousingTypes", "cautionText", "unsupportedConditions"),
                "additionalProperties", false
        );
    }

    private EligibilityRuleExtractionResult toExtractionResult(JsonNode response) {
        JsonNode content = response.path("content");
        for (JsonNode block : content) {
            if ("tool_use".equals(block.path("type").asText()) && TOOL_NAME.equals(block.path("name").asText())) {
                EligibilityExtractionToolInput toolInput = objectMapper.convertValue(
                        block.path("input"), EligibilityExtractionToolInput.class);
                return toDomainResult(toolInput, content);
            }
        }
        throw new IllegalStateException("Claude API 응답에 자격요건 규칙 추출 tool_use가 없습니다");
    }

    private EligibilityRuleExtractionResult toDomainResult(EligibilityExtractionToolInput toolInput, JsonNode rawContent) {
        Set<LoanHousingType> supportedHousingTypes = toolInput.supportedHousingTypes() == null
                ? Set.of()
                : toolInput.supportedHousingTypes().stream()
                        .map(LoanHousingType::valueOf)
                        .collect(Collectors.toUnmodifiableSet());

        List<UnsupportedCondition> unsupportedConditions = toolInput.unsupportedConditions() == null
                ? List.of()
                : toolInput.unsupportedConditions().stream()
                        .map(dto -> new UnsupportedCondition(dto.sourceText(), dto.reason(), dto.reviewType()))
                        .toList();

        return new EligibilityRuleExtractionResult(
                model,
                toolInput.ruleDefinition(),
                supportedHousingTypes,
                toolInput.cautionText(),
                unsupportedConditions,
                rawContent);
    }

    private void validateConfiguration() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("ANTHROPIC_API_KEY가 설정되지 않았습니다");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalStateException("규칙 추출용 Claude 모델명이 설정되지 않았습니다");
        }
    }
}
