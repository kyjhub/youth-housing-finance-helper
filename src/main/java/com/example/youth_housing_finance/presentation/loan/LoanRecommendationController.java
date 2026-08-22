package com.example.youth_housing_finance.presentation.loan;

import com.example.youth_housing_finance.application.loan.LoanEligibilityRecommendationService.RecommendationResult;
import com.example.youth_housing_finance.application.loan.LoanEligibilityRecommendationService;
import com.example.youth_housing_finance.application.markettransaction.NearestMolitTransactionService;
import com.example.youth_housing_finance.domain.model.MolitTransaction;
import com.example.youth_housing_finance.presentation.loan.dto.LoanApplicantRequest;
import com.example.youth_housing_finance.presentation.loan.dto.LoanApplicationScenarioRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/loan-recommendations")
@RequiredArgsConstructor
public class LoanRecommendationController {

    private final LoanEligibilityRecommendationService recommendationService;
    private final NearestMolitTransactionService nearestMolitTransactionService;

    @PostMapping("/applicant")
    public RecommendationResult recommendByApplicant(
            @RequestBody LoanApplicantRequest applicant
    ) {
        return recommendationService.recommend(applicant.toDomain());
    }

    @PostMapping("/with-target-house")
    public FullRecommendationResponse recommendWithTargetHouse(
            @RequestBody FullRecommendationRequest request
    ) {
        RecommendationResult result = recommendationService.recommend(
                request.applicant().toDomain(),
                request.applicationScenario().toDomain());

        LoanApplicationScenarioRequest scenario = request.applicationScenario();
        MolitTransaction nearestTransaction = nearestMolitTransactionService.findNearest(
                        scenario.targetHouseType(),
                        scenario.desiredRegion(),
                        scenario.housingType(),
                        scenario.exclusiveArea())
                .orElse(null);

        return new FullRecommendationResponse(result, nearestTransaction);
    }

    public record FullRecommendationRequest(
            LoanApplicantRequest applicant,
            LoanApplicationScenarioRequest applicationScenario
    ) {
    }

    public record FullRecommendationResponse(
            RecommendationResult recommendationResult,
            MolitTransaction nearestMarketTransaction
    ) {
    }
}
