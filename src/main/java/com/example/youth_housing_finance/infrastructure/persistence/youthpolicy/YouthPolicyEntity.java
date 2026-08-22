package com.example.youth_housing_finance.infrastructure.persistence.youthpolicy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

@Entity
@Builder
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class YouthPolicyEntity {

    @Id
    private String plcyNo;
    private String bscPlanCycl;
    private String bscPlanPlcyWayNo;
    private String bscPlanFcsAsmtNo;
    private String bscPlanAsmtNo;
    private String pvsnInstGroupCd;
    private String plcyPvsnMthdCd;
    private String plcyAprvSttsCd;
    private String plcyNm;
    private String plcyKywdNm;
    @Column(columnDefinition = "text")
    private String plcyExplnCn;
    private String lclsfNm;
    private String mclsfNm;
    @Column(columnDefinition = "text")
    private String plcySprtCn;
    private String sprvsnInstCd;
    private String sprvsnInstCdNm;
    private String sprvsnInstPicNm;
    private String operInstCd;
    private String operInstCdNm;
    private String operInstPicNm;
    private String sprtSclLmtYn;
    private String aplyPrdSeCd;
    private String bizPrdSeCd;
    private String bizPrdBgngYmd;
    private String bizPrdEndYmd;
    @Column(columnDefinition = "text")
    private String bizPrdEtcCn;
    @Column(columnDefinition = "text")
    private String plcyAplyMthdCn;
    @Column(columnDefinition = "text")
    private String srngMthdCn;
    @Column(columnDefinition = "text")
    private String aplyUrlAddr;
    @Column(columnDefinition = "text")
    private String sbmsnDcmntCn;
    @Column(columnDefinition = "text")
    private String etcMttrCn;
    @Column(columnDefinition = "text")
    private String refUrlAddr1;
    @Column(columnDefinition = "text")
    private String refUrlAddr2;
    private String sprtSclCnt;
    private String sprtArvlSeqYn;
    private String sprtTrgtMinAge;
    private String sprtTrgtMaxAge;
    private String sprtTrgtAgeLmtYn;
    private String mrgSttsCd;
    private String earnCndSeCd;
    private String earnMinAmt;
    private String earnMaxAmt;
    @Column(columnDefinition = "text")
    private String earnEtcCn;
    @Column(columnDefinition = "text")
    private String addAplyQlfcCndCn;
    @Column(columnDefinition = "text")
    private String ptcpPrpTrgtCn;
    private String inqCnt;
    private String rgtrInstCd;
    private String rgtrInstCdNm;
    private String rgtrUpInstCd;
    private String rgtrUpInstCdNm;
    private String rgtrHghrkInstCd;
    private String rgtrHghrkInstCdNm;
    @Column(columnDefinition = "text")
    private String zipCd;
    private String plcyMajorCd;
    private String jobCd;
    private String schoolCd;
    private String aplyYmd;
    private String frstRegDt;
    private String lastMdfcnDt;
    private String sbizCd;

}
