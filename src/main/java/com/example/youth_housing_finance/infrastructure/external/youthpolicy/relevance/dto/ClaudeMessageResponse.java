package com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ClaudeMessageResponse(
        List<ClaudeToolUseBlock> content,
        String stop_reason
) {
}
