package com.example.youth_housing_finance.infrastructure.external.molit.detachedhouse;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.MolitTransactionSnapshot;
import com.example.youth_housing_finance.domain.port.MarketPriceProvider;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import com.example.youth_housing_finance.infrastructure.external.molit.MolitRentAggregator;
import com.example.youth_housing_finance.infrastructure.external.molit.detachedhouse.dto.MolitDetachedHouseRentItem;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class MolitDetachedHouseRentAdapter implements MarketPriceProvider {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final MolitDetachedHouseRentClient client;
    private final MolitRentAggregator aggregator;

    public MolitDetachedHouseRentAdapter(MolitDetachedHouseRentClient client, MolitRentAggregator aggregator) {
        this.client = client;
        this.aggregator = aggregator;
    }

    @Override
    public List<MolitTransactionSnapshot> fetchAll() {
        YearMonth previousMonth = YearMonth.now(KOREA_ZONE).minusMonths(1);
        Map<LawdCode, List<MolitDetachedHouseRentItem>> itemsByLawdCode = new EnumMap<>(LawdCode.class);

        for (LawdCode lawdCode : LawdCode.values()) {
            itemsByLawdCode.put(lawdCode, client.fetchAll(lawdCode.code(), previousMonth));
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
