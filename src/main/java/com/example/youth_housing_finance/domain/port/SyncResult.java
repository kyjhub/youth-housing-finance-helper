package com.example.youth_housing_finance.domain.port;

import com.example.youth_housing_finance.domain.rule.EligibilityRule;

import java.util.Map;

public record SyncResult(
        int synchronizedCount,
        Map<String, EligibilityRule> eligibilityRules
) {
    public SyncResult {
        eligibilityRules = Map.copyOf(eligibilityRules);
    }

    public static SyncResult of(int synchronizedCount) {
        return new SyncResult(synchronizedCount, Map.of());
    }
}
