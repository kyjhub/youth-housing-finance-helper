package com.example.youth_housing_finance.domain.rule;

import com.example.youth_housing_finance.domain.model.UserProfile;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * programId -&gt; EligibilityRule 매핑. 새 정책 자격요건 추가는 기존 규칙 클래스를 건드리지 않고
 * {@link #register} 호출 한 줄을 더하는 것으로 끝난다 (OCP).
 */
@Component
public class PolicyEligibilityRegistry {

    private final Map<String, EligibilityRule> rules = new HashMap<>();

    /**
     * 아래 수치(나이/소득/자산/지역 조건)는 사용자가 확인해준 값이 아니라 Claude가 만든
     * 미검증 placeholder다. 실제 온통청년/주택도시기금 공시 자격요건으로 교체하기 전까지는
     * 이 서비스가 산출하는 매칭 결과를 신뢰하면 안 된다.
     */
    @PostConstruct
    void init() {
        register("BEOTIMOK",
                new AgeRangeRule(19, 34)
                        .and(new IncomeCeilingRule(new BigDecimal("50000000")))
                        .and(new AssetCeilingRule(new BigDecimal("325000000")))
        );
        register("YOUTH_MONTHLY_RENT",
                new AgeRangeRule(19, 34)
                        .and(new IncomeCeilingRule(new BigDecimal("26000000")))
                        .and(new RegionRule("서울", "경기", "인천"))
        );
    }

    public void register(String programId, EligibilityRule rule) {
        rules.put(programId, rule);
    }

    public boolean isEligible(String programId, UserProfile profile) {
        return rules.getOrDefault(programId, p -> false).isSatisfiedBy(profile);
    }
}
