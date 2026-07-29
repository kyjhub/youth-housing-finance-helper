package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "eligibility_rule_set",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_eligibility_rule_set_product_version",
                columnNames = {"product_id", "version"}))
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class EligibilityRuleSetEntity {

    @Id
    @Column(length = 100)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private HousingFundLoanProductEntity product;

    @Column(nullable = false)
    private Integer version;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "eligibility_rule_set_housing_type",
            joinColumns = @JoinColumn(name = "rule_set_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "housing_type", nullable = false, length = 20)
    @Builder.Default
    private Set<LoanHousingType> supportedHousingTypes = new HashSet<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rule_definition", nullable = false, columnDefinition = "jsonb")
    private JsonNode ruleDefinition;

    @Column(nullable = false, columnDefinition = "text")
    private String cautionText;
}
