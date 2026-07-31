package com.example.youth_housing_finance.infrastructure.persistence.loan;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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

    @OneToMany(
            mappedBy = "terms",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    @Builder.Default
    private List<LoanProductTermDetailEntity> details = new ArrayList<>();

    @Column(name = "caution_text", nullable = false, columnDefinition = "text")
    private String cautionText;

    @Column(name = "official_url", nullable = false, length = 1000)
    private String officialUrl;

    @Column(name = "verified_date", nullable = false)
    private LocalDate verifiedDate;

    void addDetail(LoanProductTermDetailEntity detail) {
        details.add(detail);
        detail.attachTo(this);
    }
}
