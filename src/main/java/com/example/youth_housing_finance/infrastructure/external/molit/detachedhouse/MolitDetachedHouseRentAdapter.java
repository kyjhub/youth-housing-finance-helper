package com.example.youth_housing_finance.infrastructure.external.molit.detachedhouse;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.MolitTransactionSnapshot;
import com.example.youth_housing_finance.domain.port.MarketPriceProvider;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import com.example.youth_housing_finance.infrastructure.external.molit.MolitRentAggregator;
import com.example.youth_housing_finance.infrastructure.external.molit.detachedhouse.dto.MolitDetachedHouseRentItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class MolitDetachedHouseRentAdapter implements MarketPriceProvider {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final MolitDetachedHouseRentClient client;
    private final MolitRentAggregator aggregator;
    private final int monthsBack;

    public MolitDetachedHouseRentAdapter(MolitDetachedHouseRentClient client, MolitRentAggregator aggregator,
                                         @Value("${app.molit.detachedhouse-rent.months-back:4}") int monthsBack) {
        if (monthsBack < 1) {
            throw new IllegalArgumentException("months-back은 1 이상이어야 합니다");
        }
        this.client = client;
        this.aggregator = aggregator;
        this.monthsBack = monthsBack;
    }

    @Override
    public List<MolitTransactionSnapshot> fetchAll() {
        YearMonth referenceMonth = YearMonth.now(KOREA_ZONE);
        Map<LawdCode, List<MolitDetachedHouseRentItem>> itemsByLawdCode = new EnumMap<>(LawdCode.class);

        for (LawdCode lawdCode : LawdCode.values()) {
            List<MolitDetachedHouseRentItem> items = new ArrayList<>();
            for (int offset = 0; offset < monthsBack; offset++) {
                items.addAll(client.fetchAll(lawdCode.code(), referenceMonth.minusMonths(offset)));
            }
            itemsByLawdCode.put(lawdCode, items);
        }

        // 단독·다가구는 전용면적(excluUseAr) 필드가 없어 연면적(totalFloorAr)으로 대체한다.
        return aggregator.toSnapshots(
                itemsByLawdCode, BuildingType.DETACHED_HOUSE, MolitDetachedHouseRentItem::totalFloorAr);
    }

    @Override
    public String sourceName() {
        return "molit-detachedhouse-rent";
    }
}
