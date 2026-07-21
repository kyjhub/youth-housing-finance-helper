package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.model.UserProfileFixtures;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class IncomeCeilingRuleTest {

    private final EligibilityRule rule = new IncomeCeilingRule(new BigDecimal("50000000"));

    @Test
    void 소득이_상한_이하면_통과() {
        UserProfile profile = UserProfileFixtures.of(25, 40_000_000, 0, "서울", HouseholdType.SINGLE);
        assertThat(rule.isSatisfiedBy(profile)).isTrue();
    }

    @Test
    void 소득이_상한_초과면_탈락() {
        UserProfile profile = UserProfileFixtures.of(25, 60_000_000, 0, "서울", HouseholdType.SINGLE);
        assertThat(rule.isSatisfiedBy(profile)).isFalse();
    }
}
