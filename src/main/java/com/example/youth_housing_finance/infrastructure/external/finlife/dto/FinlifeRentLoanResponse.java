package com.example.youth_housing_finance.infrastructure.external.finlife.dto;

import java.util.List;

public record FinlifeRentLoanResponse(Result result) {

    public record Result(
            String prdt_div,
            String err_cd,
            String err_msg,
            String total_count,
            String max_page_no,
            String now_page_no,
            List<FinlifeLoanBaseItem> baseList,
            List<FinlifeLoanOptionItem> optionList
    ) {
    }
}
