package com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ClaudeToolUseBlock(
        String type,
        String name,
        ToolInput input
) {
    public record ToolInput(List<RelevanceVerdict> verdicts) {
    }
}
