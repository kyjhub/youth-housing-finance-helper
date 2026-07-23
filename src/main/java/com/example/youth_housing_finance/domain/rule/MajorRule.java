package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.Major;
import com.example.youth_housing_finance.domain.model.UserProfile;

import java.util.Set;

public class MajorRule implements EligibilityRule {

    private final Set<Major> allowed;

    public MajorRule(Set<Major> allowed) {
        this.allowed = Set.copyOf(allowed);
    }

    public MajorRule(Major... allowed) {
        this(Set.of(allowed));
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return profile.major() == Major.ANY || allowed.contains(profile.major());
    }
}
