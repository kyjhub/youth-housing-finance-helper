package com.example.youth_housing_finance.infrastructure.persistence;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_market_price_reference_snapshot",
        columnNames = {"region", "building_type", "housing_type", "year_month"}
))
public class MarketPriceReferenceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String region;

    @Enumerated(EnumType.STRING)
    @Column(name = "building_type", nullable = false)
    private BuildingType buildingType;

    @Enumerated(EnumType.STRING)
    @Column(name = "housing_type", nullable = false)
    private HousingType housingType;

    @Column(name = "year_month", nullable = false, length = 7)
    private String yearMonth;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal medianDeposit;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal medianMonthlyRent;

    public Long getId() {
        return id;
    }

    public String getRegion() {
        return region;
    }

    public BuildingType getBuildingType() {
        return buildingType;
    }

    public HousingType getHousingType() {
        return housingType;
    }

    public String getYearMonth() {
        return yearMonth;
    }

    public BigDecimal getMedianDeposit() {
        return medianDeposit;
    }

    public BigDecimal getMedianMonthlyRent() {
        return medianMonthlyRent;
    }
}
