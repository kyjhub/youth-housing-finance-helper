package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.UserProfile;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PolicyEligibilityRegistry {

    private final Map<String, Map<String, EligibilityRule>> rulesBySource = new ConcurrentHashMap<>();

    /**
     * 특정 소스의 규칙 전체를 원자적으로 교체한다. 이번 sync 결과에 없는 programId는
     * 자연히 사라진다(삭제된 정책/상품의 규칙이 남는 문제 해결). ConcurrentHashMap.put은
     * 원자적이라 동시에 들어오는 isEligible 조회가 교체 중간 상태를 보지 않는다.
     */
    public void replaceSourceRules(String sourceName, Map<String, EligibilityRule> newRules) {
        rulesBySource.put(sourceName, Map.copyOf(newRules));
    }

    public boolean isEligible(String sourceName, String programId, UserProfile profile) {
        EligibilityRule rule = rulesBySource.getOrDefault(sourceName, Map.of()).get(programId);
        return rule == null || rule.isSatisfiedBy(profile);
    }
}
