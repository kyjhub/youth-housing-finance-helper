package com.example.youth_housing_finance.infrastructure.persistence.molit;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface MolitTransactionJpaRepository extends JpaRepository<MolitTransactionEntity, Long> {

    @Query("""
            SELECT t FROM MolitTransactionEntity t
            WHERE t.buildingType IN :buildingTypes
              AND t.lawdCd = :lawdCd
              AND t.housingType = :housingType
              AND t.exclusiveArea IS NOT NULL
            ORDER BY ABS(t.exclusiveArea - :exclusiveArea) ASC
            """)
    List<MolitTransactionEntity> findNearestByLawdCd(
            @Param("buildingTypes") List<BuildingType> buildingTypes,
            @Param("lawdCd") String lawdCd,
            @Param("housingType") HousingType housingType,
            @Param("exclusiveArea") BigDecimal exclusiveArea);

    @Query("""
            SELECT t FROM MolitTransactionEntity t
            WHERE t.buildingType IN :buildingTypes
              AND t.region = :region
              AND t.housingType = :housingType
              AND t.exclusiveArea IS NOT NULL
            ORDER BY ABS(t.exclusiveArea - :exclusiveArea) ASC
            """)
    List<MolitTransactionEntity> findNearestByRegion(
            @Param("buildingTypes") List<BuildingType> buildingTypes,
            @Param("region") String region,
            @Param("housingType") HousingType housingType,
            @Param("exclusiveArea") BigDecimal exclusiveArea);
}
