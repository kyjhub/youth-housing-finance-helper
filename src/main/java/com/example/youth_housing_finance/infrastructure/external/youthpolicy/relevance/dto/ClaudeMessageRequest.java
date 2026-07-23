package com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance.dto;

import java.util.List;
import java.util.Map;

public record ClaudeMessageRequest(
        String model,
        int max_tokens,
        String system,
        List<Message> messages,
        List<Tool> tools,
        ToolChoice tool_choice
) {
    public record Message(String role, String content) {
    }

    public record Tool(String name, String description, Map<String, Object> input_schema) {
    }

    public record ToolChoice(String type, String name) {
    }
}
