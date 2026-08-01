package com.example.youth_housing_finance.presentation.loan;

import com.example.youth_housing_finance.application.loan.LoanEligibilityRecommendationService;
import com.example.youth_housing_finance.application.loan.LoanEligibilityRecommendationService.RecommendationResult;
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

    @PostMapping("/applicant")
    public RecommendationResult recommendByApplicant(
            @RequestBody LoanApplicantRequest applicant
    ) {
        return recommendationService.recommend(applicant.toDomain());
    }

    @PostMapping("/with-target-house")
    public RecommendationResult recommendWithTargetHouse(
            @RequestBody FullRecommendationRequest request
    ) {
        return recommendationService.recommend(
                request.applicant().toDomain(),
                request.applicationScenario().toDomain());
    }

    public record FullRecommendationRequest(
            LoanApplicantRequest applicant,
            LoanApplicationScenarioRequest applicationScenario
    ) {
    }
}
