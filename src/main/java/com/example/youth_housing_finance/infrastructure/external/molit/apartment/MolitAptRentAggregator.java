package com.example.youth_housing_finance.infrastructure.external.molit.apartment;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.example.youth_housing_finance.domain.model.MarketPriceReference;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import com.example.youth_housing_finance.infrastructure.external.molit.apartment.dto.MolitAptRentResponse.Item;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class MolitAptRentAggregator {

    private static final BigDecimal TEN_THOUSAND = new BigDecimal("10000");

    public List<MarketPriceReference> aggregate(Map<LawdCode, List<Item>> itemsByLawdCode,
                                                 YearMonth referenceMonth) {
        Map<GroupKey, Amounts> groups = new HashMap<>();

        itemsByLawdCode.forEach((lawdCode, items) -> items.forEach(item -> {
            BigDecimal monthlyRent = parseAmount(item.monthlyRent());
            HousingType housingType = monthlyRent.signum() == 0 ? HousingType.JEONSE : HousingType.WOLSE;
            GroupKey key = new GroupKey(lawdCode.regionGroup(), housingType);
            Amounts amounts = groups.computeIfAbsent(key, ignored -> new Amounts());
            amounts.deposits.add(parseAmount(item.deposit()).multiply(TEN_THOUSAND));
            amounts.monthlyRents.add(monthlyRent.multiply(TEN_THOUSAND));
        }));

        return groups.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new MarketPriceReference(
                        entry.getKey().region(),
                        BuildingType.APARTMENT,
                        entry.getKey().housingType(),
                        referenceMonth,
                        median(entry.getValue().deposits),
                        median(entry.getValue().monthlyRents)))
                .toList();
    }

    private BigDecimal parseAmount(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("MOLIT 거래 금액이 비어 있습니다");
        }
        try {
            return new BigDecimal(value.replace(",", "").trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("MOLIT 거래 금액 형식이 올바르지 않습니다: " + value, e);
        }
    }

    private BigDecimal median(List<BigDecimal> values) {
        if (values.isEmpty()) {
            throw new IllegalArgumentException("중앙값을 계산할 거래 데이터가 없습니다");
        }
        List<BigDecimal> sorted = values.stream().sorted().toList();
        int middle = sorted.size() / 2;
        if (sorted.size() % 2 == 1) {
            return sorted.get(middle);
        }
        return sorted.get(middle - 1).add(sorted.get(middle))
                .divide(BigDecimal.TWO, 2, RoundingMode.HALF_UP);
    }

    private record GroupKey(String region, HousingType housingType) implements Comparable<GroupKey> {
        @Override
        public int compareTo(GroupKey other) {
            int regionComparison = region.compareTo(other.region);
            return regionComparison != 0 ? regionComparison : housingType.compareTo(other.housingType);
        }
    }

    private static final class Amounts {
        private final List<BigDecimal> deposits = new ArrayList<>();
        private final List<BigDecimal> monthlyRents = new ArrayList<>();
    }
}
