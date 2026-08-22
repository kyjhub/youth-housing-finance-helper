package com.example.youth_housing_finance.infrastructure.persistence.molit;

import com.example.youth_housing_finance.domain.model.MolitTransaction;
import com.example.youth_housing_finance.domain.model.MolitTransactionSnapshot;

public final class MolitTransactionMapper {

    private MolitTransactionMapper() {
    }

    public static MolitTransaction toDomain(MolitTransactionEntity entity) {
        return new MolitTransaction(
                entity.getBuildingType(),
                entity.getRegion(),
                entity.getHousingType(),
                entity.getDealYearMonth(),
                entity.getDeposit(),
                entity.getMonthlyRent(),
                entity.getExclusiveArea());
    }

    public static MolitTransactionEntity toEntity(MolitTransactionSnapshot snapshot) {
        return new MolitTransactionEntity(
                null,
                snapshot.buildingType(),
                snapshot.lawdCd(),
                snapshot.region(),
                snapshot.housingType(),
                snapshot.dealYearMonth(),
                snapshot.deposit(),
                snapshot.monthlyRent(),
                snapshot.exclusiveArea(),
                snapshot.rawItem());
    }
}
