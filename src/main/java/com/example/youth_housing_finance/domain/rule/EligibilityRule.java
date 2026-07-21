package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.UserProfile;

@FunctionalInterface
public interface EligibilityRule {

    boolean isSatisfiedBy(UserProfile profile);

    default EligibilityRule and(EligibilityRule other) {
        return profile -> this.isSatisfiedBy(profile) && other.isSatisfiedBy(profile);
    }

    default EligibilityRule or(EligibilityRule other) {
        return profile -> this.isSatisfiedBy(profile) || other.isSatisfiedBy(profile);
    }

    default EligibilityRule negate() {
        return profile -> !this.isSatisfiedBy(profile);
    }
}
