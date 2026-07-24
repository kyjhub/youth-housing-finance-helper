package com.example.youth_housing_finance.infrastructure.external.finlife.dto;

public record FinlifeLoanBaseItem(
        String dcls_month,
        String fin_co_no,
        String kor_co_nm,
        String fin_prdt_cd,
        String fin_prdt_nm,
        String join_way,
        String loan_inci_expn,
        String erly_rpay_fee,
        String dly_rate,
        String loan_lmt,
        String dcls_strt_day,
        String dcls_end_day,
        String fin_co_subm_day
) {
}
