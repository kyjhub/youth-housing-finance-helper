package com.example.youth_housing_finance.infrastructure.external.finlife.dto;

import java.math.BigDecimal;

public record FinlifeLoanOptionItem(
        String dcls_month,
        String fin_co_no,
        String fin_prdt_cd,
        String rpay_type,
        String rpay_type_nm,
        String lend_rate_type,
        String lend_rate_type_nm,
        BigDecimal lend_rate_min,
        BigDecimal lend_rate_max,
        BigDecimal lend_rate_avg
) {
}
