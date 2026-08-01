package com.example.youth_housing_finance.infrastructure.persistence.loan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "loan_product_terms")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LoanProductTermsEntity {

    @Id
    @Column(name = "product_id", length = 100)
    private String productId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private LoanProductEntity product;

    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    @Column(name = "loan_target", nullable = false, columnDefinition = "text")
    private String loanTarget;

    @Column(name = "interest_rate", nullable = false, columnDefinition = "text")
    private String interestRate;

    @Column(name = "loan_limit", nullable = false, columnDefinition = "text")
    private String loanLimit;

    @Column(name = "loan_period", nullable = false, columnDefinition = "text")
    private String loanPeriod;

    @Column(name = "caution_text", nullable = false, columnDefinition = "text")
    private String cautionText;

    @Column(name = "official_url", nullable = false, length = 1000)
    private String officialUrl;

    void update(
            String productName,
            String loanTarget,
            String interestRate,
            String loanLimit,
            String loanPeriod,
            String cautionText,
            String officialUrl
    ) {
        this.productName = productName;
        this.loanTarget = loanTarget;
        this.interestRate = interestRate;
        this.loanLimit = loanLimit;
        this.loanPeriod = loanPeriod;
        this.cautionText = cautionText;
        this.officialUrl = officialUrl;
    }
}
