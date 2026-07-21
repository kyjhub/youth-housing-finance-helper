package com.example.youth_housing_finance.infrastructure.external.molit.apartment.dto;

import com.example.youth_housing_finance.infrastructure.external.molit.MolitRentItem;

public record MolitAptRentItem(
        String sggCd,
        String umdNm,
        String aptNm,
        String dealYear,
        String dealMonth,
        String dealDay,
        String deposit,
        String monthlyRent,
        String excluUseAr,
        String floor,
        String buildYear,
        String jibun,
        String aptSeq,
        String contractTerm,
        String contractType,
        String preDeposit,
        String preMonthlyRent,
        String roadnm,
        String roadnmbcd,
        String roadnmbonbun,
        String roadnmbubun,
        String roadnmcd,
        String roadnmseq,
        String roadnmsggcd,
        String useRRRight
) implements MolitRentItem {
}
