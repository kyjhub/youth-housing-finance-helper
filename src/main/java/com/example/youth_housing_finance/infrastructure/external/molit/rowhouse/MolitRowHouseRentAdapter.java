package com.example.youth_housing_finance.infrastructure.external.molit.rowhouse;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.MolitTransactionSnapshot;
import com.example.youth_housing_finance.domain.port.MarketPriceProvider;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import com.example.youth_housing_finance.infrastructure.external.molit.MolitRentAggregator;
import com.example.youth_housing_finance.infrastructure.external.molit.rowhouse.dto.MolitRowHouseRentItem;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class MolitRowHouseRentAdapter implements MarketPriceProvider {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final MolitRowHouseRentClient client;
    private final MolitRentAggregator aggregator;

    public MolitRowHouseRentAdapter(MolitRowHouseRentClient client, MolitRentAggregator aggregator) {
        this.client = client;
        this.aggregator = aggregator;
    }

    @Override
    public List<MolitTransactionSnapshot> fetchAll() {
        YearMonth previousMonth = YearMonth.now(KOREA_ZONE).minusMonths(1);
        Map<LawdCode, List<MolitRowHouseRentItem>> itemsByLawdCode = new EnumMap<>(LawdCode.class);

        for (LawdCode lawdCode : LawdCode.values()) {
            itemsByLawdCode.put(lawdCode, client.fetchAll(lawdCode.code(), previousMonth));
        }

        return aggregator.toSnapshots(itemsByLawdCode, BuildingType.ROW_HOUSE, MolitRowHouseRentItem::excluUseAr);
    }

    @Override
    public String sourceName() {
        return "molit-rowhouse-rent";
    }
}
