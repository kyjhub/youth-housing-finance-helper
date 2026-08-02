package com.example.youth_housing_finance.domain.model;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;

/**
 * MOLIT 실거래가 API에서 받은 개별 거래 원본을 DB에 그대로 저장하기 위한 동기화 전용 모델.
 * {@link MolitTransaction}은 화면 응답용으로 필요한 값만 추린 record이고, 이건 저장에 필요한
 * 원본 API 응답(rawItem)과 시군구 코드까지 전부 담는다.
 */
public record MolitTransactionSnapshot(
        BuildingType buildingType,
        String lawdCd,
        String region,
        HousingType housingType,
        String dealYearMonth,
        BigDecimal deposit,
        BigDecimal monthlyRent,
        BigDecimal exclusiveArea,
        JsonNode rawItem
) {
}
