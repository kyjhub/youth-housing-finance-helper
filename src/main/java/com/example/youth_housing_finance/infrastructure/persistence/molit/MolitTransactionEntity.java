package com.example.youth_housing_finance.infrastructure.persistence.molit;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

/**
 * MOLIT 실거래가 API에서 받은 개별 거래 건을 중앙값으로 집계하지 않고 원본 그대로 저장한다.
 * 사용자가 입력한 대상주택 조건(지역+건물유형+임차방식+전용면적)과 가장 가까운 실거래 1건을
 * 조회하는 용도. exclusiveArea는 아파트/오피스텔/연립다세대는 API의 excluUseAr(전용면적),
 * 단독·다가구는 totalFloorAr(연면적)을 매핑한 값이라 건물유형이 다르면 단순 비교는 부정확할
 * 수 있다 — 그래서 조회 시 buildingType을 먼저 필터링한 뒤에만 면적으로 정렬한다.
 * rawItem에는 MOLIT API 원본 응답 필드를 전부 보존해서, 화면에 필요한 값이 추가로 생기면
 * 재수집 없이 골라 쓸 수 있게 한다.
 */
@Entity
@Table(name = "molit_transaction")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class MolitTransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "building_type", nullable = false, length = 40)
    private BuildingType buildingType;

    @Column(name = "lawd_cd", nullable = false, length = 5)
    private String lawdCd;

    @Column(nullable = false)
    private String region;

    @Enumerated(EnumType.STRING)
    @Column(name = "housing_type", nullable = false, length = 20)
    private HousingType housingType;

    @Column(name = "deal_year_month", nullable = false, length = 7)
    private String dealYearMonth;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal deposit;

    @Column(name = "monthly_rent", nullable = false, precision = 19, scale = 2)
    private BigDecimal monthlyRent;

    @Column(name = "exclusive_area", precision = 10, scale = 2)
    private BigDecimal exclusiveArea;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_item", nullable = false, columnDefinition = "jsonb")
    private JsonNode rawItem;
}
