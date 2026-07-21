package com.example.youth_housing_finance.infrastructure.persistence;

import com.example.youth_housing_finance.domain.model.ProgramCategory;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

@Entity
public class SupportProgramEntity {

    @Id
    private String programId;

    private String name;

    @Enumerated(EnumType.STRING)
    private ProgramCategory category;

    @Lob
    private String description;

    @Lob
    private String eligibilitySummary;

    private String applicationPeriod;

    @Lob
    private String requiredDocuments;

    private String sourceName;

    protected SupportProgramEntity() {
    }

    public SupportProgramEntity(String programId, String name, ProgramCategory category, String description,
                                 String eligibilitySummary, String applicationPeriod, String requiredDocuments,
                                 String sourceName) {
        this.programId = programId;
        this.name = name;
        this.category = category;
        this.description = description;
        this.eligibilitySummary = eligibilitySummary;
        this.applicationPeriod = applicationPeriod;
        this.requiredDocuments = requiredDocuments;
        this.sourceName = sourceName;
    }

    public String getProgramId() {
        return programId;
    }

    public String getName() {
        return name;
    }

    public ProgramCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getEligibilitySummary() {
        return eligibilitySummary;
    }

    public String getApplicationPeriod() {
        return applicationPeriod;
    }

    public String getRequiredDocuments() {
        return requiredDocuments;
    }

    public String getSourceName() {
        return sourceName;
    }
}
