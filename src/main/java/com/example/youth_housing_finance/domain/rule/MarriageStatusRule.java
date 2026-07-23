package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.MarriageStatus;
import com.example.youth_housing_finance.domain.model.UserProfile;

import java.util.Set;

public class MarriageStatusRule implements EligibilityRule {

    private final Set<MarriageStatus> allowed;

    public MarriageStatusRule(Set<MarriageStatus> allowed) {
        this.allowed = Set.copyOf(allowed);
    }

    public MarriageStatusRule(MarriageStatus... allowed) {
        this(Set.of(allowed));
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return profile.marriageStatus() == MarriageStatus.ANY || allowed.contains(profile.marriageStatus());
    }
}
