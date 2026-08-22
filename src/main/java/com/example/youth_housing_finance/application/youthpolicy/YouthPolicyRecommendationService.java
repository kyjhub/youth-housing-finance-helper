package com.example.youth_housing_finance.application.youthpolicy;

import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.model.YouthPolicyRecommendation;
import com.example.youth_housing_finance.domain.rule.PolicyEligibilityRegistry;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.YouthPolicyAdapter;
import com.example.youth_housing_finance.infrastructure.persistence.youthpolicy.YouthPolicyJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.youthpolicy.YouthPolicyRecommendationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class YouthPolicyRecommendationService {

    private final YouthPolicyJpaRepository repository;
    private final PolicyEligibilityRegistry eligibilityRegistry;

    public List<YouthPolicyRecommendation> recommend(UserProfile profile) {
        return repository.findAll().stream()
                .filter(entity -> eligibilityRegistry.isEligible(
                        YouthPolicyAdapter.SOURCE_NAME, entity.getPlcyNo(), profile))
                .map(YouthPolicyRecommendationMapper::toDomain)
                .toList();
    }
}
