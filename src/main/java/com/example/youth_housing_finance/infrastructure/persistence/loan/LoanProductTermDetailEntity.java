package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanComponentType;
import jakarta.persistence.Column;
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

import java.math.BigDecimal;

@Entity
@Table(
        name = "loan_product_term_detail",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_loan_product_term_detail_component",
                columnNames = {"product_id", "component_type"}))
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LoanProductTermDetailEntity {

    @Id
    @Column(length = 140)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private LoanProductTermsEntity terms;

    @Enumerated(EnumType.STRING)
    @Column(name = "component_type", nullable = false, length = 30)
    private LoanComponentType componentType;        // 보증금, 월세

    @Column(name = "minimum_interest_rate", precision = 7, scale = 4)
    private BigDecimal minimumInterestRate;

    @Column(name = "maximum_interest_rate", precision = 7, scale = 4)
    private BigDecimal maximumInterestRate;

    @Column(name = "advertised_maximum_loan_amount")
    private Long advertisedMaximumLoanAmount;

    @Column(name = "interest_rate_summary", nullable = false, columnDefinition = "text")
    private String interestRateSummary;

    @Column(name = "loan_limit_summary", nullable = false, columnDefinition = "text")
    private String loanLimitSummary;

    void attachTo(LoanProductTermsEntity terms) {
        this.terms = terms;
    }
}
