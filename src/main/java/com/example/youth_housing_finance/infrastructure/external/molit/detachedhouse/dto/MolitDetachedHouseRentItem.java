package com.example.youth_housing_finance.infrastructure.external.molit.detachedhouse.dto;

import com.example.youth_housing_finance.infrastructure.external.molit.MolitRentItem;

public record MolitDetachedHouseRentItem(
        String sggCd,
        String houseType,
        String umdNm,
        String totalFloorAr,
        String dealYear,
        String dealMonth,
        String dealDay,
        String deposit,
        String monthlyRent,
        String buildYear,
        String contractTerm,
        String contractType,
        String useRRRight,
        String preDeposit,
        String preMonthlyRent
) implements MolitRentItem {
}
