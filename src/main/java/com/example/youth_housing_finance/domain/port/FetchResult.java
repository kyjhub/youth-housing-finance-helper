package com.example.youth_housing_finance.domain.port;

import com.example.youth_housing_finance.domain.model.SupportProgram;
import com.example.youth_housing_finance.domain.rule.EligibilityRule;

import java.util.List;
import java.util.Map;

public record FetchResult(
        List<SupportProgram> programs,
        Map<String, EligibilityRule> eligibilityRules
) {
    public FetchResult {
        programs = List.copyOf(programs);
        eligibilityRules = Map.copyOf(eligibilityRules);
    }

    public static FetchResult of(List<SupportProgram> programs) {
        return new FetchResult(programs, Map.of());
    }
}
