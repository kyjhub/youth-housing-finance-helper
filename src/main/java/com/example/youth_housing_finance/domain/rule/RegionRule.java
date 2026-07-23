package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.UserProfile;

import java.util.Set;

public class RegionRule implements EligibilityRule {

    private final Set<String> allowedRegions;

    public RegionRule(Set<String> allowedRegions) {
        this.allowedRegions = Set.copyOf(allowedRegions);
    }

    public RegionRule(String... allowedRegions) {
        this(Set.of(allowedRegions));
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return allowedRegions.contains(profile.region());
    }
}
