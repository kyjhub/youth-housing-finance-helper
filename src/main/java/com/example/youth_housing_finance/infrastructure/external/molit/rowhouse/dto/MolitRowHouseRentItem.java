package com.example.youth_housing_finance.infrastructure.external.molit.rowhouse.dto;

import com.example.youth_housing_finance.infrastructure.external.molit.MolitRentItem;

public record MolitRowHouseRentItem(
        String sggCd,
        String umdNm,
        String houseType,
        String mhouseNm,
        String jibun,
        String buildYear,
        String excluUseAr,
        String dealYear,
        String dealMonth,
        String dealDay,
        String deposit,
        String monthlyRent,
        String floor,
        String contractTerm,
        String contractType,
        String useRRRight,
        String preDeposit,
        String preMonthlyRent
) implements MolitRentItem {
}
