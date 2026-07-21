package com.example.youth_housing_finance.infrastructure.external.molit.apartment;

import com.example.youth_housing_finance.domain.model.MarketPriceReference;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import com.example.youth_housing_finance.infrastructure.external.molit.apartment.dto.MolitAptRentResponse.Item;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MolitAptRentAggregatorTest {

    private final MolitAptRentAggregator aggregator = new MolitAptRentAggregator();

    @Test
    void 짝수_거래의_중앙값은_지수표기가_아닌_일반_숫자로_유지() {
        Map<LawdCode, List<Item>> items = Map.of(
                LawdCode.JONGNO, List.of(item("20,000", "0"), item("40,000", "0"))
        );

        MarketPriceReference result = aggregator.aggregate(items, YearMonth.of(2026, 7)).getFirst();

        assertThat(result.medianDeposit().toString()).isEqualTo("300000000.00");
    }

    private Item item(String deposit, String monthlyRent) {
        return new Item(null, null, null, null, null, null, deposit, monthlyRent, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null);
    }
}
