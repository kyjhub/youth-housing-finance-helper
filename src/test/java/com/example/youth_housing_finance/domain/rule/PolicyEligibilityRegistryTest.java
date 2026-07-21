package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.model.UserProfileFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PolicyEligibilityRegistryTest {

    private PolicyEligibilityRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new PolicyEligibilityRegistry();
        registry.init();
    }

    @Test
    void 등록되지_않은_프로그램은_항상_탈락() {
        UserProfile profile = UserProfileFixtures.of(25, 0, 0, "서울", HouseholdType.SINGLE);
        assertThat(registry.isEligible("UNKNOWN", profile)).isFalse();
    }

    @Test
    void 버팀목대출_자격조건_충족시_통과() {
        UserProfile profile = UserProfileFixtures.of(25, 40_000_000, 100_000_000, "서울", HouseholdType.SINGLE);
        assertThat(registry.isEligible("BEOTIMOK", profile)).isTrue();
    }

    @Test
    void 버팀목대출_소득초과시_탈락() {
        UserProfile profile = UserProfileFixtures.of(25, 60_000_000, 100_000_000, "서울", HouseholdType.SINGLE);
        assertThat(registry.isEligible("BEOTIMOK", profile)).isFalse();
    }

    @Test
    void 청년월세지원_대상지역_아니면_탈락() {
        UserProfile profile = UserProfileFixtures.of(25, 20_000_000, 0, "부산", HouseholdType.SINGLE);
        assertThat(registry.isEligible("YOUTH_MONTHLY_RENT", profile)).isFalse();
    }
}
