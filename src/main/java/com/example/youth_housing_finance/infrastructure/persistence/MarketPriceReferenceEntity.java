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

import java.math.BigDecimal;

@Entity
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

    protected MarketPriceReferenceEntity() {
    }

    public MarketPriceReferenceEntity(String region, BuildingType buildingType, HousingType housingType,
                                      String yearMonth, BigDecimal medianDeposit, BigDecimal medianMonthlyRent) {
        this.region = region;
        this.buildingType = buildingType;
        this.housingType = housingType;
        this.yearMonth = yearMonth;
        this.medianDeposit = medianDeposit;
        this.medianMonthlyRent = medianMonthlyRent;
    }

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
