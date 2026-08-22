package com.example.youth_housing_finance.infrastructure.external.claude.dto;

import java.util.List;
import java.util.Map;

public record ClaudeMessageRequest(
        String model,
        int max_tokens,
        String system,
        List<Message> messages,
        List<Object> tools,
        ToolChoice tool_choice
) {
    public record Message(String role, String content) {
    }

    /**
     * 우리가 정의하는 커스텀 툴. web_fetch 같은 Anthropic 서버사이드 툴은 {@code type}/{@code name}만
     * 있는 {@code Map}으로 {@code tools}에 함께 넣는다({@code tools} 필드가 {@code List<Object>}인 이유).
     */
    public record Tool(String name, String description, Map<String, Object> input_schema) {
    }

    public record ToolChoice(String type, String name) {
    }
}
