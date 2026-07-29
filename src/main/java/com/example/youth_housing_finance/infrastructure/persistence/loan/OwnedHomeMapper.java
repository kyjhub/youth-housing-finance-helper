package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.OwnedHome;

import java.util.Objects;

public final class OwnedHomeMapper {

    private OwnedHomeMapper() {
    }

    public static OwnedHome toDomain(OwnedHomeEntity entity) {
        Objects.requireNonNull(entity, "보유주택 엔티티는 null일 수 없습니다");

        return new OwnedHome(
                entity.getId(),
                entity.getApplicantProfile().getId(),
                entity.getLawdCode(),
                entity.getHomeType(),
                entity.getPrice(),
                entity.getPurchaseDate()
        );
    }
}
