package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.model.UserProfileFixtures;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AssetCeilingRuleTest {

    private final EligibilityRule rule = new AssetCeilingRule(new BigDecimal("325000000"));

    @Test
    void 자산이_상한_이하면_통과() {
        UserProfile profile = UserProfileFixtures.of(25, 0, 100_000_000, "서울", HouseholdType.SINGLE);
        assertThat(rule.isSatisfiedBy(profile)).isTrue();
    }

    @Test
    void 자산이_상한_초과면_탈락() {
        UserProfile profile = UserProfileFixtures.of(25, 0, 400_000_000, "서울", HouseholdType.SINGLE);
        assertThat(rule.isSatisfiedBy(profile)).isFalse();
    }
}
