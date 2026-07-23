package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.EmploymentStatus;
import com.example.youth_housing_finance.domain.model.UserProfile;

import java.util.Set;

public class EmploymentStatusRule implements EligibilityRule {

    private final Set<EmploymentStatus> allowed;

    public EmploymentStatusRule(Set<EmploymentStatus> allowed) {
        this.allowed = Set.copyOf(allowed);
    }

    public EmploymentStatusRule(EmploymentStatus... allowed) {
        this(Set.of(allowed));
    }

    @Override
    public boolean isSatisfiedBy(UserProfile profile) {
        return profile.employmentStatus() == EmploymentStatus.ANY || allowed.contains(profile.employmentStatus());
    }
}
