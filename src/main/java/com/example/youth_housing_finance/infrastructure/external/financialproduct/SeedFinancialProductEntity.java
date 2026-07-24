package com.example.youth_housing_finance.infrastructure.external.financialproduct;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class SeedFinancialProductEntity {

    @Id
    private String productId;
    private String name;
    @Column(columnDefinition = "text")
    private String description;
    @Column(columnDefinition = "text")
    private String eligibilitySummary;
    private String applicationPeriod;
    @Column(columnDefinition = "text")
    private String requiredDocuments;
    private String providerName;
}
