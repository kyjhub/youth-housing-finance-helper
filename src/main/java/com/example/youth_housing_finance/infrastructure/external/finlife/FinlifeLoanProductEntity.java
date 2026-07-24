package com.example.youth_housing_finance.infrastructure.external.finlife;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Builder
@Getter
@Setter(AccessLevel.PACKAGE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class FinlifeLoanProductEntity {

    @Id
    private String programId;
    private String dclsMonth;
    private String finCoNo;
    private String korCoNm;
    private String finPrdtCd;
    private String finPrdtNm;
    private String joinWay;
    @Column(columnDefinition = "text")
    private String loanInciExpn;
    @Column(columnDefinition = "text")
    private String erlyRpayFee;
    @Column(columnDefinition = "text")
    private String dlyRate;
    @Column(columnDefinition = "text")
    private String loanLmt;
    private String dclsStrtDay;
    private String dclsEndDay;
    private String finCoSubmDay;

    @Builder.Default
    private String eligibilityCheckStatus = "NOT_ATTEMPTED";
    private String eligibilitySourceUrl;
    @Column(columnDefinition = "text")
    private String eligibilityExtractedText;
    private Instant eligibilityCheckedAt;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<FinlifeLoanOptionEntity> options = new ArrayList<>();
}
