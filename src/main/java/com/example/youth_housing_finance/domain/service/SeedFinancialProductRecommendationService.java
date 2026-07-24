package com.example.youth_housing_finance.domain.service;

import com.example.youth_housing_finance.domain.model.SeedFinancialProductRecommendation;
import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.rule.PolicyEligibilityRegistry;
import com.example.youth_housing_finance.infrastructure.external.financialproduct.SeedFinancialProductEntity;
import com.example.youth_housing_finance.infrastructure.external.financialproduct.SeedFinancialProductJpaRepository;
import com.example.youth_housing_finance.infrastructure.external.financialproduct.FinancialProductSeedAdapter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SeedFinancialProductRecommendationService {

    private final SeedFinancialProductJpaRepository repository;
    private final PolicyEligibilityRegistry eligibilityRegistry;

    public List<SeedFinancialProductRecommendation> recommend(UserProfile profile) {
        return repository.findAll().stream()
                .filter(entity -> eligibilityRegistry.isEligible(
                        FinancialProductSeedAdapter.SOURCE_NAME, entity.getProductId(), profile))
                .map(this::toRecommendation)
                .toList();
    }

    private SeedFinancialProductRecommendation toRecommendation(SeedFinancialProductEntity entity) {
        return new SeedFinancialProductRecommendation(
                entity.getProductId(),
                entity.getName(),
                entity.getDescription(),
                entity.getEligibilitySummary(),
                entity.getApplicationPeriod(),
                entity.getRequiredDocuments(),
                entity.getProviderName()
        );
    }
}
