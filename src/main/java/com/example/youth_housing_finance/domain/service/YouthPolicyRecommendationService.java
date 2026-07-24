package com.example.youth_housing_finance.domain.service;

import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.model.YouthPolicyApplication;
import com.example.youth_housing_finance.domain.model.YouthPolicyEligibility;
import com.example.youth_housing_finance.domain.model.YouthPolicyRecommendation;
import com.example.youth_housing_finance.domain.rule.PolicyEligibilityRegistry;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.YouthPolicyEntity;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.YouthPolicyAdapter;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.YouthPolicyJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

import static com.example.youth_housing_finance.infrastructure.external.youthpolicy.YouthPolicyValueParser.joinNonBlank;
import static com.example.youth_housing_finance.infrastructure.external.youthpolicy.YouthPolicyValueParser.parseDecimal;
import static com.example.youth_housing_finance.infrastructure.external.youthpolicy.YouthPolicyValueParser.parseInteger;

@Service
@RequiredArgsConstructor
public class YouthPolicyRecommendationService {

    private static final String ANNUAL_INCOME_CODE = "0043002";
    private static final BigDecimal TEN_THOUSAND = new BigDecimal("10000");

    private final YouthPolicyJpaRepository repository;
    private final PolicyEligibilityRegistry eligibilityRegistry;

    public List<YouthPolicyRecommendation> recommend(UserProfile profile) {
        return repository.findAll().stream()
                .filter(entity -> eligibilityRegistry.isEligible(
                        YouthPolicyAdapter.SOURCE_NAME, entity.getPlcyNo(), profile))
                .map(this::toRecommendation)
                .toList();
    }

    private YouthPolicyRecommendation toRecommendation(YouthPolicyEntity entity) {
        Integer minimumAge = null;
        Integer maximumAge = null;
        if ("Y".equalsIgnoreCase(entity.getSprtTrgtAgeLmtYn())) {
            minimumAge = parseInteger(entity.getSprtTrgtMinAge(), entity.getPlcyNo(), "sprtTrgtMinAge");
            maximumAge = parseInteger(entity.getSprtTrgtMaxAge(), entity.getPlcyNo(), "sprtTrgtMaxAge");
        }

        BigDecimal minimumAnnualIncome = null;
        BigDecimal maximumAnnualIncome = null;
        if (ANNUAL_INCOME_CODE.equals(entity.getEarnCndSeCd())) {
            minimumAnnualIncome = toWon(parseDecimal(
                    entity.getEarnMinAmt(), entity.getPlcyNo(), "earnMinAmt"));
            maximumAnnualIncome = toWon(parseDecimal(
                    entity.getEarnMaxAmt(), entity.getPlcyNo(), "earnMaxAmt"));
        }

        return new YouthPolicyRecommendation(
                entity.getPlcyNo(),
                entity.getPlcyNm(),
                entity.getPlcyExplnCn(),
                entity.getPlcySprtCn(),
                new YouthPolicyEligibility(
                        minimumAge,
                        maximumAge,
                        minimumAnnualIncome,
                        maximumAnnualIncome,
                        joinNonBlank(entity.getEarnEtcCn(), entity.getAddAplyQlfcCndCn())
                ),
                new YouthPolicyApplication(
                        entity.getAplyYmd(),
                        entity.getPlcyAplyMthdCn(),
                        entity.getAplyUrlAddr(),
                        entity.getSbmsnDcmntCn()
                ),
                providerName(entity)
        );
    }

    private BigDecimal toWon(BigDecimal amountInTenThousandWon) {
        return amountInTenThousandWon == null ? null : amountInTenThousandWon.multiply(TEN_THOUSAND);
    }

    private String providerName(YouthPolicyEntity entity) {
        return hasText(entity.getOperInstCdNm())
                ? entity.getOperInstCdNm()
                : entity.getSprvsnInstCdNm();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
