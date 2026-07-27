package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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

    @Column(name = "product_id", nullable = false, length = 100)
    private String productId;

    @Column(nullable = false)
    private Integer version;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rule_definition", nullable = false, columnDefinition = "jsonb")
    private JsonNode ruleDefinition;

    @Column(nullable = false, columnDefinition = "text")
    private String cautionText;
}
