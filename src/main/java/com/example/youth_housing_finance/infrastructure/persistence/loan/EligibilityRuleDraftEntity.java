package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.authoring.DraftStatus;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "eligibility_rule_draft")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class EligibilityRuleDraftEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private LoanProductEntity product;

    @Column(name = "source_url", nullable = false, columnDefinition = "text")
    private String sourceUrl;

    @Column(name = "ai_model", nullable = false, length = 100)
    private String aiModel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "ai_raw_response", nullable = false, columnDefinition = "jsonb")
    private JsonNode aiRawResponse;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rule_definition", columnDefinition = "jsonb")
    private JsonNode ruleDefinition;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "eligibility_rule_draft_housing_type",
            joinColumns = @JoinColumn(name = "draft_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "housing_type", nullable = false, length = 20)
    @Builder.Default
    private Set<LoanHousingType> supportedHousingTypes = new HashSet<>();

    @Column(name = "caution_text", columnDefinition = "text")
    private String cautionText;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "unsupported_conditions", columnDefinition = "jsonb")
    private JsonNode unsupportedConditions;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "eligibility_rule_draft_validation_error",
            joinColumns = @JoinColumn(name = "draft_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "error_message", nullable = false, columnDefinition = "text")
    @Builder.Default
    private List<String> validationErrors = List.of();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DraftStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "published_rule_set_id", length = 100)
    private String publishedRuleSetId;

    @Column(name = "published_version")
    private Integer publishedVersion;

    public void markValidated(Instant now) {
        this.status = DraftStatus.VALIDATED;
        this.validationErrors = List.of();
        this.updatedAt = now;
    }

    public void markValidationFailed(List<String> errors, Instant now) {
        this.status = DraftStatus.VALIDATION_FAILED;
        this.validationErrors = List.copyOf(errors);
        this.updatedAt = now;
    }

    public void markApproved(String approvedBy, Instant now) {
        this.status = DraftStatus.APPROVED;
        this.approvedBy = approvedBy;
        this.approvedAt = now;
        this.updatedAt = now;
    }

    public void markPublished(String publishedRuleSetId, Integer publishedVersion, Instant now) {
        this.status = DraftStatus.PUBLISHED;
        this.publishedRuleSetId = publishedRuleSetId;
        this.publishedVersion = publishedVersion;
        this.updatedAt = now;
    }
}
