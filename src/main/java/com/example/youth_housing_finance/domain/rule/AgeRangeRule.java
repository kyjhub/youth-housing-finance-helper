package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.UserProfile;

public class AgeRangeRule implements EligibilityRule {

    private final int minAge;
    private final int maxAge;

    public AgeRangeRule(int minAge, int maxAge) {
        this.minAge = minAge;
        this.maxAge = maxAge;
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return profile.age() >= minAge && profile.age() <= maxAge;
    }
}
