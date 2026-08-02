package com.example.youth_housing_finance.domain.service;

import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.model.YouthPolicyApplication;
import com.example.youth_housing_finance.domain.model.YouthPolicyBusinessPeriod;
import com.example.youth_housing_finance.domain.model.YouthPolicyEligibility;
import com.example.youth_housing_finance.domain.model.YouthPolicyRecommendation;
import com.example.youth_housing_finance.domain.model.YouthPolicySupportScale;
import com.example.youth_housing_finance.domain.rule.PolicyEligibilityRegistry;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.YouthPolicyEntity;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.YouthPolicyAdapter;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.YouthPolicyJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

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
            if (isUnrestrictedAgeRange(minimumAge, maximumAge)) {
                minimumAge = null;
                maximumAge = null;
            }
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
                entity.getLclsfNm() + " > " + entity.getMclsfNm(),
                entity.getPlcyExplnCn(),
                entity.getPlcySprtCn(),
                new YouthPolicyEligibility(
                        minimumAge,
                        maximumAge,
                        minimumAnnualIncome,
                        maximumAnnualIncome,
                        joinNonBlank(entity.getEarnEtcCn(), entity.getAddAplyQlfcCndCn()),
                        blankToNull(entity.getPtcpPrpTrgtCn())
                ),
                new YouthPolicySupportScale(
                        parseInteger(entity.getSprtSclCnt(), entity.getPlcyNo(), "sprtSclCnt"),
                        parseYesNo(entity.getSprtSclLmtYn()),
                        parseYesNo(entity.getSprtArvlSeqYn())
                ),
                new YouthPolicyBusinessPeriod(
                        blankToNull(entity.getBizPrdBgngYmd()),
                        blankToNull(entity.getBizPrdEndYmd()),
                        blankToNull(entity.getBizPrdEtcCn())
                ),
                new YouthPolicyApplication(
                        entity.getAplyYmd(),
                        entity.getPlcyAplyMthdCn(),
                        entity.getSrngMthdCn(),
                        entity.getAplyUrlAddr(),
                        entity.getSbmsnDcmntCn()
                ),
                nonBlankValues(entity.getRefUrlAddr1(), entity.getRefUrlAddr2()),
                blankToNull(entity.getEtcMttrCn()),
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

    private boolean isUnrestrictedAgeRange(Integer minimumAge, Integer maximumAge) {
        return Integer.valueOf(0).equals(minimumAge) && Integer.valueOf(0).equals(maximumAge);
    }

    private List<String> nonBlankValues(String... values) {
        return Stream.of(values)
                .filter(this::hasText)
                .map(String::trim)
                .toList();
    }

    private String blankToNull(String value) {
        return hasText(value) ? value.trim() : null;
    }

    private Boolean parseYesNo(String value) {
        if (!hasText(value)) {
            return null;
        }
        if ("Y".equalsIgnoreCase(value.trim())) {
            return true;
        }
        if ("N".equalsIgnoreCase(value.trim())) {
            return false;
        }
        return null;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
