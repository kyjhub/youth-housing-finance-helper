package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.model.UserProfileFixtures;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AgeRangeRuleTest {

    private final EligibilityRule rule = new AgeRangeRule(19, 34);

    @Test
    void 범위_안_나이는_통과() {
        UserProfile profile = UserProfileFixtures.of(25, 0, 0, "서울", HouseholdType.SINGLE);
        assertThat(rule.isSatisfiedBy(profile)).isTrue();
    }

    @Test
    void 범위_아래_나이는_탈락() {
        UserProfile profile = UserProfileFixtures.of(18, 0, 0, "서울", HouseholdType.SINGLE);
        assertThat(rule.isSatisfiedBy(profile)).isFalse();
    }

    @Test
    void 범위_위_나이는_탈락() {
        UserProfile profile = UserProfileFixtures.of(35, 0, 0, "서울", HouseholdType.SINGLE);
        assertThat(rule.isSatisfiedBy(profile)).isFalse();
    }
}
