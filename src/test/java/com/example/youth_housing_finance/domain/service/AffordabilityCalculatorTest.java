package com.example.youth_housing_finance.domain.service;

import com.example.youth_housing_finance.domain.model.AffordabilityResult;
import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.DesiredHousing;
import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.example.youth_housing_finance.domain.model.MarketPriceReference;
import com.example.youth_housing_finance.domain.model.UserProfile;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class AffordabilityCalculatorTest {

    private final AffordabilityCalculator calculator = new AffordabilityCalculator();

    @Test
    void 소득대비_주거비_비율이_30퍼센트_이하면_적정으로_판단() {
        UserProfile profile = new UserProfile(28, new BigDecimal("36000000"), new BigDecimal("50000000"),
                "서울", HouseholdType.SINGLE, HousingType.WOLSE);
        DesiredHousing desired = new DesiredHousing(HousingType.WOLSE, new BigDecimal("10000000"), new BigDecimal("500000"));
        MarketPriceReference market = new MarketPriceReference("서울", BuildingType.OFFICETEL, HousingType.WOLSE, YearMonth.of(2026, 6),
                new BigDecimal("15000000"), new BigDecimal("600000"));

        AffordabilityResult result = calculator.diagnose(profile, desired, market);

        assertThat(result.affordable()).isTrue();
        assertThat(result.aboveMarketAverage()).isFalse();
    }

    @Test
    void 소득대비_주거비_비율이_30퍼센트_초과면_부적정으로_판단() {
        UserProfile profile = new UserProfile(28, new BigDecimal("24000000"), new BigDecimal("10000000"),
                "서울", HouseholdType.SINGLE, HousingType.WOLSE);
        DesiredHousing desired = new DesiredHousing(HousingType.WOLSE, new BigDecimal("5000000"), new BigDecimal("900000"));
        MarketPriceReference market = new MarketPriceReference("서울", BuildingType.OFFICETEL, HousingType.WOLSE, YearMonth.of(2026, 6),
                new BigDecimal("15000000"), new BigDecimal("600000"));

        AffordabilityResult result = calculator.diagnose(profile, desired, market);

        assertThat(result.affordable()).isFalse();
        assertThat(result.aboveMarketAverage()).isTrue();
    }
}
