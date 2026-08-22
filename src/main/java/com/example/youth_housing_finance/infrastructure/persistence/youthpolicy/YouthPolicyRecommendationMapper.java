package com.example.youth_housing_finance.infrastructure.persistence.youthpolicy;

import com.example.youth_housing_finance.domain.model.YouthPolicyApplication;
import com.example.youth_housing_finance.domain.model.YouthPolicyBusinessPeriod;
import com.example.youth_housing_finance.domain.model.YouthPolicyEligibility;
import com.example.youth_housing_finance.domain.model.YouthPolicyRecommendation;
import com.example.youth_housing_finance.domain.model.YouthPolicySupportScale;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static com.example.youth_housing_finance.infrastructure.persistence.youthpolicy.YouthPolicyValueParser.joinNonBlank;
import static com.example.youth_housing_finance.infrastructure.persistence.youthpolicy.YouthPolicyValueParser.parseDecimal;
import static com.example.youth_housing_finance.infrastructure.persistence.youthpolicy.YouthPolicyValueParser.parseInteger;

/**
 * 온통청년 원본 필드를 그대로 담고 있는 {@link YouthPolicyEntity}를 도메인 record로 변환한다.
 * 코드값("0043002" 등), "Y"/"N" 플래그, 만원 단위 금액 같은 온통청년 스키마 지식은
 * 전부 이 클래스 안에서만 다루고 경계 밖으로 내보내지 않는다.
 */
public final class YouthPolicyRecommendationMapper {

    private static final String ANNUAL_INCOME_CODE = "0043002";
    private static final BigDecimal TEN_THOUSAND = new BigDecimal("10000");

    private YouthPolicyRecommendationMapper() {
    }

    public static YouthPolicyRecommendation toDomain(YouthPolicyEntity entity) {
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

    private static BigDecimal toWon(BigDecimal amountInTenThousandWon) {
        return amountInTenThousandWon == null ? null : amountInTenThousandWon.multiply(TEN_THOUSAND);
    }

    private static String providerName(YouthPolicyEntity entity) {
        return hasText(entity.getOperInstCdNm())
                ? entity.getOperInstCdNm()
                : entity.getSprvsnInstCdNm();
    }

    private static boolean isUnrestrictedAgeRange(Integer minimumAge, Integer maximumAge) {
        return Integer.valueOf(0).equals(minimumAge) && Integer.valueOf(0).equals(maximumAge);
    }

    private static List<String> nonBlankValues(String... values) {
        return Stream.of(values)
                .filter(YouthPolicyRecommendationMapper::hasText)
                .map(String::trim)
                .toList();
    }

    private static String blankToNull(String value) {
        return hasText(value) ? value.trim() : null;
    }

    private static Boolean parseYesNo(String value) {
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

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
