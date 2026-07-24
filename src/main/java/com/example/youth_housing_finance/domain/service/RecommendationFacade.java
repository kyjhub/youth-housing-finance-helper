package com.example.youth_housing_finance.domain.service;

import com.example.youth_housing_finance.domain.model.RecommendationResult;
import com.example.youth_housing_finance.domain.model.UserProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RecommendationFacade {

    private final YouthPolicyRecommendationService youthPolicyRecommendationService;
    private final FinlifeLoanRecommendationService finlifeLoanRecommendationService;
    private final SeedFinancialProductRecommendationService seedFinancialProductRecommendationService;

    public RecommendationResult recommend(UserProfile profile) {
        return new RecommendationResult(
                youthPolicyRecommendationService.recommend(profile),
                finlifeLoanRecommendationService.recommend(profile),
                seedFinancialProductRecommendationService.recommend(profile)
        );
    }
}
