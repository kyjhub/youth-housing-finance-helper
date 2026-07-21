package com.example.youth_housing_finance.domain.service;

import com.example.youth_housing_finance.domain.model.SupportProgram;
import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.rule.PolicyEligibilityRegistry;
import com.example.youth_housing_finance.infrastructure.persistence.SupportProgramJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.SupportProgramMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 요청 경로는 외부 API를 직접 호출하지 않고 배치로 적재된 DB만 조회한다.
 * 자격 판단은 {@link PolicyEligibilityRegistry}에 위임하므로, 이 클래스는 어떤 프로그램이
 * 온통청년/금융상품/그 밖의 어떤 소스에서 왔는지 전혀 알지 못한다.
 */
@Service
public class PolicyRecommendEngine {

    private final SupportProgramJpaRepository repository;
    private final PolicyEligibilityRegistry eligibilityRegistry;

    public PolicyRecommendEngine(SupportProgramJpaRepository repository, PolicyEligibilityRegistry eligibilityRegistry) {
        this.repository = repository;
        this.eligibilityRegistry = eligibilityRegistry;
    }

    public List<SupportProgram> recommend(UserProfile profile) {
        return repository.findAll().stream()
                .filter(entity -> eligibilityRegistry.isEligible(entity.getProgramId(), profile))
                .map(SupportProgramMapper::toDomain)
                .toList();
    }
}
