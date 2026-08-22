package com.example.youth_housing_finance.infrastructure.external.molit;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.example.youth_housing_finance.domain.model.LawdCode;
import com.example.youth_housing_finance.domain.model.MolitTransactionSnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * MOLIT 실거래가 개별 항목을 중앙값으로 집계하지 않고, 원본 그대로
 * {@link MolitTransactionSnapshot}으로 변환한다. 사용자 대상주택 조건과 전용면적이 가장
 * 가까운 실거래 1건을 찾는 데 쓰기 때문에, 집계값이 아니라 개별 거래를 그대로 보존해야 한다.
 */
@Component
public class MolitRentAggregator {

    private static final BigDecimal TEN_THOUSAND = new BigDecimal("10000");

    private final ObjectMapper objectMapper;

    public MolitRentAggregator(@Qualifier("externalDataObjectMapper") ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public <T extends MolitRentItem> List<MolitTransactionSnapshot> toSnapshots(
            Map<LawdCode, List<T>> itemsByLawdCode,
            BuildingType buildingType,
            Function<T, String> areaExtractor
    ) {
        List<MolitTransactionSnapshot> snapshots = new ArrayList<>();
        itemsByLawdCode.forEach((lawdCode, items) -> items.forEach(item -> {
            BigDecimal deposit = parseAmount(item.deposit()).multiply(TEN_THOUSAND);
            BigDecimal monthlyRent = parseAmount(item.monthlyRent()).multiply(TEN_THOUSAND);
            HousingType housingType = monthlyRent.signum() == 0 ? HousingType.JEONSE : HousingType.WOLSE;
            BigDecimal exclusiveArea = parseArea(areaExtractor.apply(item));
            String dealYearMonth = item.dealYear() + "-" + pad(item.dealMonth());

            snapshots.add(new MolitTransactionSnapshot(
                    buildingType,
                    lawdCode.code(),
                    lawdCode.regionGroup(),
                    housingType,
                    dealYearMonth,
                    deposit,
                    monthlyRent,
                    exclusiveArea,
                    objectMapper.valueToTree(item)));
        }));
        return snapshots;
    }

    private String pad(String month) {
        return month != null && month.length() == 1 ? "0" + month : month;
    }

    private BigDecimal parseAmount(String value) {
        if (value == null || value.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(value.replace(",", "").trim());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private BigDecimal parseArea(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value.replace(",", "").trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
