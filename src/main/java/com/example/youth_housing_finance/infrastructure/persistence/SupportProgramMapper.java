package com.example.youth_housing_finance.infrastructure.persistence;

import com.example.youth_housing_finance.domain.model.SupportProgram;

public final class SupportProgramMapper {

    private SupportProgramMapper() {
    }

    public static SupportProgramEntity toEntity(SupportProgram program) {
        return new SupportProgramEntity(
                program.programId(),
                program.name(),
                program.category(),
                program.description(),
                program.eligibilitySummary(),
                program.applicationPeriod(),
                program.requiredDocuments(),
                program.sourceName()
        );
    }

    public static SupportProgram toDomain(SupportProgramEntity entity) {
        return new SupportProgram(
                entity.getProgramId(),
                entity.getName(),
                entity.getCategory(),
                entity.getDescription(),
                entity.getEligibilitySummary(),
                entity.getApplicationPeriod(),
                entity.getRequiredDocuments(),
                entity.getSourceName()
        );
    }
}
