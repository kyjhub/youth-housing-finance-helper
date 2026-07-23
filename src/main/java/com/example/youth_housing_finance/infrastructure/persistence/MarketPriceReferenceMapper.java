package com.example.youth_housing_finance.infrastructure.persistence;

import com.example.youth_housing_finance.domain.model.MarketPriceReference;

import java.time.YearMonth;

public final class MarketPriceReferenceMapper {

    private MarketPriceReferenceMapper() {
    }

    public static MarketPriceReferenceEntity toEntity(MarketPriceReference reference) {
        return new MarketPriceReferenceEntity(
                null,
                reference.region(),
                reference.buildingType(),
                reference.housingType(),
                reference.yearMonth().toString(),
                reference.medianDeposit(),
                reference.medianMonthlyRent()
        );
    }

    public static MarketPriceReference toDomain(MarketPriceReferenceEntity entity) {
        return new MarketPriceReference(
                entity.getRegion(),
                entity.getBuildingType(),
                entity.getHousingType(),
                YearMonth.parse(entity.getYearMonth()),
                entity.getMedianDeposit(),
                entity.getMedianMonthlyRent()
        );
    }
}
