package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.model.UserProfileFixtures;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class EligibilityRuleCompositionTest {

    @Test
    void and로_조합하면_모든_조건을_만족해야_통과() {
        EligibilityRule rule = new AgeRangeRule(19, 34)
                .and(new IncomeCeilingRule(new BigDecimal("50000000")));

        UserProfile eligible = UserProfileFixtures.of(25, 40_000_000, 0, "서울", HouseholdType.SINGLE);
        UserProfile overIncome = UserProfileFixtures.of(25, 60_000_000, 0, "서울", HouseholdType.SINGLE);

        assertThat(rule.isSatisfiedBy(eligible)).isTrue();
        assertThat(rule.isSatisfiedBy(overIncome)).isFalse();
    }

    @Test
    void or로_조합하면_하나만_만족해도_통과() {
        EligibilityRule rule = new RegionRule("서울").or(new RegionRule("경기"));

        UserProfile inSeoul = UserProfileFixtures.of(25, 0, 0, "서울", HouseholdType.SINGLE);
        UserProfile inBusan = UserProfileFixtures.of(25, 0, 0, "부산", HouseholdType.SINGLE);

        assertThat(rule.isSatisfiedBy(inSeoul)).isTrue();
        assertThat(rule.isSatisfiedBy(inBusan)).isFalse();
    }

    @Test
    void negate는_결과를_반전한다() {
        EligibilityRule rule = new AgeRangeRule(19, 34).negate();
        UserProfile youngAdult = UserProfileFixtures.of(25, 0, 0, "서울", HouseholdType.SINGLE);

        assertThat(rule.isSatisfiedBy(youngAdult)).isFalse();
    }
}
