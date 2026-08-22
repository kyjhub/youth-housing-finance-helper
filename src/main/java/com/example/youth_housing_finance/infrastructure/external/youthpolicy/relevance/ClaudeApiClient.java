package com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance;

import com.example.youth_housing_finance.infrastructure.external.claude.dto.ClaudeMessageRequest;
import com.example.youth_housing_finance.infrastructure.external.claude.dto.ClaudeMessageResponse;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.dto.YouthPolicyItem;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance.dto.ClaudeToolUseBlock;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance.dto.RelevanceVerdict;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class ClaudeApiClient {

    private static final String ENDPOINT = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final String TOOL_NAME = "report_relevance";
    private static final int MAX_TOKENS = 2_048;

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public ClaudeApiClient(RestClient.Builder restClientBuilder,
                           @Value("${app.claude.api-key:}") String apiKey,
                           @Value("${app.claude.model:claude-haiku-4-5-20251001}") String model) {
        this.restClient = restClientBuilder.build();
        this.apiKey = apiKey;
        this.model = model;
    }

    public List<RelevanceVerdict> classify(List<YouthPolicyItem> policies) {
        validateConfiguration();

        ClaudeMessageResponse<ClaudeToolUseBlock> response = restClient.post()
                .uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .header("x-api-key", apiKey)
                .header("anthropic-version", ANTHROPIC_VERSION)
                .body(createRequest(policies))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });

        if ("max_tokens".equals(response.stop_reason())) {
            log.error("Claude 응답이 max_tokens 한도로 잘렸습니다. batch={}건, plcyNo={}",
                    policies.size(), policies.stream().map(YouthPolicyItem::plcyNo).toList());
        }

        return extractVerdicts(response);
    }

    private ClaudeMessageRequest createRequest(List<YouthPolicyItem> policies) {
        return new ClaudeMessageRequest(
                model,
                MAX_TOKENS,
                RelevanceClassificationPrompt.SYSTEM_PROMPT,
                List.of(new ClaudeMessageRequest.Message(
                        "user", RelevanceClassificationPrompt.userMessage(policies))),
                List.<Object>of(new ClaudeMessageRequest.Tool(
                        TOOL_NAME,
                        "입력된 모든 청년정책의 주거·정착 관련성 판정 결과를 보고합니다.",
                        toolInputSchema())),
                new ClaudeMessageRequest.ToolChoice("tool", TOOL_NAME)
        );
    }

    private Map<String, Object> toolInputSchema() {
        Map<String, Object> verdictSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "plcyNo", Map.of("type", "string"),
                        "relevant", Map.of("type", "boolean")
                ),
                "required", List.of("plcyNo", "relevant"),
                "additionalProperties", false
        );
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "verdicts", Map.of(
                                "type", "array",
                                "items", verdictSchema
                        )
                ),
                "required", List.of("verdicts"),
                "additionalProperties", false
        );
    }

    private List<RelevanceVerdict> extractVerdicts(ClaudeMessageResponse<ClaudeToolUseBlock> response) {
        if (response == null || response.content() == null) {
            throw new IllegalStateException("Claude API가 빈 응답을 반환했습니다");
        }

        return response.content().stream()
                .filter(block -> "tool_use".equals(block.type()))
                .filter(block -> TOOL_NAME.equals(block.name()))
                .map(ClaudeToolUseBlock::input)
                .filter(java.util.Objects::nonNull)
                .map(ClaudeToolUseBlock.ToolInput::verdicts)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .map(List::copyOf)
                .orElseThrow(() -> new IllegalStateException("Claude API 응답에 관련성 판정 tool_use가 없습니다"));
    }

    private void validateConfiguration() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("ANTHROPIC_API_KEY가 설정되지 않았습니다");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalStateException("Claude 모델명이 설정되지 않았습니다");
        }
    }
}
