package com.example.youth_housing_finance.infrastructure.external.molit.officetel;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.MolitTransactionSnapshot;
import com.example.youth_housing_finance.domain.port.MarketPriceProvider;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import com.example.youth_housing_finance.infrastructure.external.molit.MolitRentAggregator;
import com.example.youth_housing_finance.infrastructure.external.molit.officetel.dto.MolitOfficetelRentItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class MolitOfficetelRentAdapter implements MarketPriceProvider {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final MolitOfficetelRentClient client;
    private final MolitRentAggregator aggregator;
    private final int monthsBack;

    public MolitOfficetelRentAdapter(MolitOfficetelRentClient client, MolitRentAggregator aggregator,
                                     @Value("${app.molit.officetel-rent.months-back:4}") int monthsBack) {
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
        Map<LawdCode, List<MolitOfficetelRentItem>> itemsByLawdCode = new EnumMap<>(LawdCode.class);

        for (LawdCode lawdCode : LawdCode.values()) {
            List<MolitOfficetelRentItem> items = new ArrayList<>();
            for (int offset = 0; offset < monthsBack; offset++) {
                items.addAll(client.fetchAll(lawdCode.code(), referenceMonth.minusMonths(offset)));
            }
            itemsByLawdCode.put(lawdCode, items);
        }

        return aggregator.toSnapshots(itemsByLawdCode, BuildingType.OFFICETEL, MolitOfficetelRentItem::excluUseAr);
    }

    @Override
    public String sourceName() {
        return "molit-officetel-rent";
    }
}
