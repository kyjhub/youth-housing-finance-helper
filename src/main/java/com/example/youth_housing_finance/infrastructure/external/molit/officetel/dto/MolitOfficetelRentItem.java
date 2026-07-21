package com.example.youth_housing_finance.infrastructure.external.molit.officetel.dto;

import com.example.youth_housing_finance.infrastructure.external.molit.MolitRentItem;

public record MolitOfficetelRentItem(
        String sggCd,
        String sggNm,
        String umdNm,
        String jibun,
        String offiNm,
        String excluUseAr,
        String dealYear,
        String dealMonth,
        String dealDay,
        String deposit,
        String monthlyRent,
        String floor,
        String buildYear,
        String contractTerm,
        String contractType,
        String useRRRight,
        String preDeposit,
        String preMonthlyRent
) implements MolitRentItem {
}
