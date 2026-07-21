package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.model.UserProfileFixtures;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RegionRuleTest {

    private final EligibilityRule rule = new RegionRule("서울", "경기", "인천");

    @Test
    void 허용_지역이면_통과() {
        UserProfile profile = UserProfileFixtures.of(25, 0, 0, "서울", HouseholdType.SINGLE);
        assertThat(rule.isSatisfiedBy(profile)).isTrue();
    }

    @Test
    void 허용_지역이_아니면_탈락() {
        UserProfile profile = UserProfileFixtures.of(25, 0, 0, "부산", HouseholdType.SINGLE);
        assertThat(rule.isSatisfiedBy(profile)).isFalse();
    }
}
