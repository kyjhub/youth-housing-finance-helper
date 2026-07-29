package com.example.youth_housing_finance.infrastructure.persistence.loan;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "housing_fund_loan_product")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class HousingFundLoanProductEntity {

    @Id
    @Column(length = 100)
    private String id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "provider_name", nullable = false, length = 100)
    private String providerName;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "housing_fund_loan_product_handling_institution",
            joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "institution_name", nullable = false, length = 100)
    @Builder.Default
    private List<String> handlingInstitutionNames = new ArrayList<>();
}
