package com.example.youth_housing_finance.infrastructure.persistence.finlife;

import com.example.youth_housing_finance.infrastructure.external.finlife.dto.FinlifeLoanBaseItem;
import com.example.youth_housing_finance.infrastructure.external.finlife.dto.FinlifeLoanOptionItem;

public final class FinlifeLoanProductMapper {

    private FinlifeLoanProductMapper() {
    }

    public static FinlifeLoanProductEntity newEntity(String programId) {
        return FinlifeLoanProductEntity.builder()
                .programId(programId)
                .build();
    }

    public static void updateBaseFields(FinlifeLoanProductEntity entity, FinlifeLoanBaseItem item) {
        entity.setDclsMonth(item.dcls_month());
        entity.setFinCoNo(item.fin_co_no());
        entity.setKorCoNm(item.kor_co_nm());
        entity.setFinPrdtCd(item.fin_prdt_cd());
        entity.setFinPrdtNm(item.fin_prdt_nm());
        entity.setJoinWay(item.join_way());
        entity.setLoanInciExpn(item.loan_inci_expn());
        entity.setErlyRpayFee(item.erly_rpay_fee());
        entity.setDlyRate(item.dly_rate());
        entity.setLoanLmt(item.loan_lmt());
        entity.setDclsStrtDay(item.dcls_strt_day());
        entity.setDclsEndDay(item.dcls_end_day());
        entity.setFinCoSubmDay(item.fin_co_subm_day());
    }

    public static FinlifeLoanOptionEntity toOptionEntity(
            FinlifeLoanProductEntity product,
            FinlifeLoanOptionItem item) {
        return new FinlifeLoanOptionEntity(
                null,
                product,
                item.rpay_type(),
                item.rpay_type_nm(),
                item.lend_rate_type(),
                item.lend_rate_type_nm(),
                item.lend_rate_min(),
                item.lend_rate_max(),
                item.lend_rate_avg()
        );
    }
}
