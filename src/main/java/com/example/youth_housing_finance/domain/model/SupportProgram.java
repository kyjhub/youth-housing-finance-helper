package com.example.youth_housing_finance.domain.model;

public record SupportProgram(
        String programId,
        String name,
        ProgramCategory category,
        String description,
        String eligibilitySummary,
        String applicationPeriod,
        String requiredDocuments,
        String sourceName
) {
}
