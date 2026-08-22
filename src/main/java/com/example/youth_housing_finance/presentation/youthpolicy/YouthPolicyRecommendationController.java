package com.example.youth_housing_finance.presentation.youthpolicy;

import com.example.youth_housing_finance.application.youthpolicy.YouthPolicyRecommendationService;
import com.example.youth_housing_finance.domain.model.YouthPolicyRecommendation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;

@RestController
@RequestMapping("/api/youth-policy-recommendations")
@RequiredArgsConstructor
public class YouthPolicyRecommendationController {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final YouthPolicyRecommendationService recommendationService;

    @PostMapping
    public List<YouthPolicyRecommendation> recommend(
            @RequestBody YouthPolicyApplicantRequest applicant
    ) {
        return recommendationService.recommend(applicant.toDomain(Clock.system(KOREA_ZONE)));
    }
}
