package com.example.youth_housing_finance.domain.service;

import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.example.youth_housing_finance.domain.model.SupportProgram;
import com.example.youth_housing_finance.domain.model.UserProfile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class PolicyRecommendEngineIntegrationTest {

    @Autowired
    private PolicyRecommendEngine engine;

    @Test
    void 시드로_적재된_정책_중_자격요건을_만족하는_것만_추천된다() {
        UserProfile eligibleForBoth = new UserProfile(25, new BigDecimal("24000000"), new BigDecimal("50000000"),
                "서울", HouseholdType.SINGLE, HousingType.WOLSE);

        List<SupportProgram> result = engine.recommend(eligibleForBoth);

        assertThat(result).extracting(SupportProgram::programId)
                .contains("BEOTIMOK", "YOUTH_MONTHLY_RENT");
    }

    @Test
    void 소득이_모든_상한을_초과하면_추천되지_않는다() {
        UserProfile tooHighIncome = new UserProfile(25, new BigDecimal("100000000"), new BigDecimal("50000000"),
                "서울", HouseholdType.SINGLE, HousingType.WOLSE);

        List<SupportProgram> result = engine.recommend(tooHighIncome);

        assertThat(result).extracting(SupportProgram::programId)
                .doesNotContain("BEOTIMOK", "YOUTH_MONTHLY_RENT");
    }
}
