package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.EducationLevel;
import com.example.youth_housing_finance.domain.model.UserProfile;

import java.util.Set;

public class EducationLevelRule implements EligibilityRule {

    private final Set<EducationLevel> allowed;

    public EducationLevelRule(Set<EducationLevel> allowed) {
        this.allowed = Set.copyOf(allowed);
    }

    public EducationLevelRule(EducationLevel... allowed) {
        this(Set.of(allowed));
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return profile.educationLevel() == EducationLevel.ANY || allowed.contains(profile.educationLevel());
    }
}
