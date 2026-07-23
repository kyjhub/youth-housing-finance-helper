package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.HouseholdType;
import com.example.youth_housing_finance.domain.model.UserProfile;

import java.util.Set;

public class HouseholdTypeRule implements EligibilityRule {

    private final Set<HouseholdType> allowedHouseholdTypes;

    public HouseholdTypeRule(Set<HouseholdType> allowedHouseholdTypes) {
        this.allowedHouseholdTypes = Set.copyOf(allowedHouseholdTypes);
    }

    public HouseholdTypeRule(HouseholdType... allowedHouseholdTypes) {
        this(Set.of(allowedHouseholdTypes));
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return allowedHouseholdTypes.contains(profile.householdType());
    }
}
