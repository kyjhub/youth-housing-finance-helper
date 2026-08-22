package com.example.youth_housing_finance.infrastructure.persistence.finlife;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_finlife_loan_option_product_repayment_rate",
        columnNames = {"program_id", "rpay_type", "lend_rate_type"}
))
public class FinlifeLoanOptionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private FinlifeLoanProductEntity product;

    @Column(name = "rpay_type")
    private String rpayType;
    private String rpayTypeNm;
    @Column(name = "lend_rate_type")
    private String lendRateType;
    private String lendRateTypeNm;
    private BigDecimal lendRateMin;
    private BigDecimal lendRateMax;
    private BigDecimal lendRateAvg;
}
