package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.model.UserProfileFixtures;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HouseholdTypeRuleTest {

    private final EligibilityRule rule = new HouseholdTypeRule(HouseholdType.SINGLE);

    @Test
    void 허용_세대유형이면_통과() {
        UserProfile profile = UserProfileFixtures.of(25, 0, 0, "서울", HouseholdType.SINGLE);
        assertThat(rule.isSatisfiedBy(profile)).isTrue();
    }

    @Test
    void 허용_세대유형이_아니면_탈락() {
        UserProfile profile = UserProfileFixtures.of(25, 0, 0, "서울", HouseholdType.MULTI);
        assertThat(rule.isSatisfiedBy(profile)).isFalse();
    }
}
