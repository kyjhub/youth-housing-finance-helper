package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.UserProfile;

import java.util.Set;

public class RegionRule implements EligibilityRule {

    private final Set<String> allowedRegionCodes;

    public RegionRule(Set<String> allowedRegionCodes) {
        this.allowedRegionCodes = Set.copyOf(allowedRegionCodes);
    }

    public RegionRule(String... allowedRegionCodes) {
        this(Set.of(allowedRegionCodes));
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return allowedRegionCodes.contains(profile.regionCode());
    }
}
