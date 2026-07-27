package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.RegulatedArea;

import java.util.Objects;

public final class RegulatedAreaMapper {

    private RegulatedAreaMapper() {
    }

    public static RegulatedArea toDomain(RegulatedAreaEntity entity) {
        Objects.requireNonNull(entity, "규제지역 엔티티는 null일 수 없습니다");

        return new RegulatedArea(
                entity.getId(),
                entity.getRegulationType(),
                entity.getLawdCode()
        );
    }
}
