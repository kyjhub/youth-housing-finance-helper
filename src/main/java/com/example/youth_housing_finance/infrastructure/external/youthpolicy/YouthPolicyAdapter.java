package com.example.youth_housing_finance.infrastructure.external.youthpolicy;

import com.example.youth_housing_finance.domain.model.EducationLevel;
import com.example.youth_housing_finance.domain.model.EmploymentStatus;
import com.example.youth_housing_finance.domain.model.Major;
import com.example.youth_housing_finance.domain.model.MarriageStatus;
import com.example.youth_housing_finance.domain.port.ExternalDataSyncPort;
import com.example.youth_housing_finance.domain.port.SyncResult;
import com.example.youth_housing_finance.domain.rule.AgeRangeRule;
import com.example.youth_housing_finance.domain.rule.EducationLevelRule;
import com.example.youth_housing_finance.domain.rule.EligibilityRule;
import com.example.youth_housing_finance.domain.rule.EmploymentStatusRule;
import com.example.youth_housing_finance.domain.rule.IncomeCeilingRule;
import com.example.youth_housing_finance.domain.rule.IncomeFloorRule;
import com.example.youth_housing_finance.domain.rule.MajorRule;
import com.example.youth_housing_finance.domain.rule.MarriageStatusRule;
import com.example.youth_housing_finance.domain.rule.RegionRule;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.dto.YouthPolicyApiResponse;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.dto.YouthPolicyItem;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance.HousingRelevanceClassifier;
import com.example.youth_housing_finance.infrastructure.persistence.youthpolicy.YouthPolicyJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.youthpolicy.YouthPolicyMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.example.youth_housing_finance.infrastructure.persistence.youthpolicy.YouthPolicyValueParser.parseDecimal;
import static com.example.youth_housing_finance.infrastructure.persistence.youthpolicy.YouthPolicyValueParser.parseInteger;

@Component
@Slf4j
@RequiredArgsConstructor
public class YouthPolicyAdapter implements ExternalDataSyncPort {

    public static final String SOURCE_NAME = "youth-policy-api";

    private static final int PAGE_SIZE = 300;
    private static final BigDecimal TEN_THOUSAND = new BigDecimal("10000");
    private static final String INCOME_UNRESTRICTED_CODE = "0043001";
    private static final String ANNUAL_INCOME_CODE = "0043002";
    private static final String SPECIFIC_PERIOD_CODE = "0057001";
    private static final String CLOSED_PERIOD_CODE = "0057003";
    private static final String MARRIAGE_UNRESTRICTED_CODE = "0055003";
    private static final String EMPLOYMENT_UNRESTRICTED_CODE = "0013010";
    private static final String EDUCATION_UNRESTRICTED_CODE = "0049010";
    private static final String MAJOR_UNRESTRICTED_CODE = "0011009";
    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter APPLICATION_DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private static final Map<String, MarriageStatus> MARRIAGE_CODES = Map.of(
            "0055001", MarriageStatus.MARRIED,
            "0055002", MarriageStatus.SINGLE,
            "0055003", MarriageStatus.ANY
    );
    private static final Map<String, EmploymentStatus> EMPLOYMENT_CODES = Map.ofEntries(
            Map.entry("0013001", EmploymentStatus.EMPLOYED),
            Map.entry("0013002", EmploymentStatus.SELF_EMPLOYED),
            Map.entry("0013003", EmploymentStatus.UNEMPLOYED),
            Map.entry("0013004", EmploymentStatus.FREELANCER),
            Map.entry("0013005", EmploymentStatus.DAY_LABORER),
            Map.entry("0013006", EmploymentStatus.PROSPECTIVE_ENTREPRENEUR),
            Map.entry("0013007", EmploymentStatus.SHORT_TERM_WORKER),
            Map.entry("0013008", EmploymentStatus.FARMER),
            Map.entry("0013009", EmploymentStatus.OTHER),
            Map.entry("0013010", EmploymentStatus.ANY)
    );
    private static final Map<String, EducationLevel> EDUCATION_CODES = Map.ofEntries(
            Map.entry("0049001", EducationLevel.BELOW_HIGH_SCHOOL),
            Map.entry("0049002", EducationLevel.HIGH_SCHOOL_ENROLLED),
            Map.entry("0049003", EducationLevel.HIGH_SCHOOL_EXPECTED),
            Map.entry("0049004", EducationLevel.HIGH_SCHOOL_GRADUATE),
            Map.entry("0049005", EducationLevel.UNIVERSITY_ENROLLED),
            Map.entry("0049006", EducationLevel.UNIVERSITY_EXPECTED),
            Map.entry("0049007", EducationLevel.UNIVERSITY_GRADUATE),
            Map.entry("0049008", EducationLevel.GRADUATE_SCHOOL),
            Map.entry("0049009", EducationLevel.OTHER),
            Map.entry("0049010", EducationLevel.ANY)
    );
    private static final Map<String, Major> MAJOR_CODES = Map.ofEntries(
            Map.entry("0011001", Major.HUMANITIES),
            Map.entry("0011002", Major.SOCIAL_SCIENCE),
            Map.entry("0011003", Major.BUSINESS),
            Map.entry("0011004", Major.SCIENCE),
            Map.entry("0011005", Major.ENGINEERING),
            Map.entry("0011006", Major.ARTS_SPORTS),
            Map.entry("0011007", Major.AGRICULTURE),
            Map.entry("0011008", Major.OTHER),
            Map.entry("0011009", Major.ANY)
    );
    private final YouthPolicyClient client;
    private final YouthPolicyJpaRepository youthPolicyJpaRepository;
    private final HousingRelevanceClassifier housingRelevanceClassifier;

    @Override
    public SyncResult sync() {
        List<YouthPolicyItem> candidates = fetchAllPages().stream()
                .filter(this::hasClassification)
                .filter(this::isCurrentlyOpen)
                .toList();
        List<YouthPolicyItem> items = housingRelevanceClassifier.filterRelevant(candidates);

        Map<String, EligibilityRule> eligibilityRules = items.stream().collect(Collectors.toUnmodifiableMap(
                YouthPolicyItem::plcyNo,
                this::createEligibilityRule,
                (first, ignored) -> first
        ));
        persistDetails(items);

        return new SyncResult(items.size(), eligibilityRules);
    }

    @Override
    public String sourceName() {
        return SOURCE_NAME;
    }

    private List<YouthPolicyItem> fetchAllPages() {
        Map<String, YouthPolicyItem> uniqueItems = new LinkedHashMap<>();
        int pageNumber = 1;
        int totalCount;

        do {
            YouthPolicyApiResponse response = client.searchList(pageNumber, PAGE_SIZE);
            if (response.result().pagging() == null) {
                throw new IllegalStateException("온통청년 목록 응답에 pagging 정보가 없습니다");
            }
            response.result().youthPolicyList().forEach(item -> uniqueItems.putIfAbsent(item.plcyNo(), item));
            totalCount = response.result().pagging().totCount();
            pageNumber++;
        } while ((long) (pageNumber - 1) * PAGE_SIZE < totalCount);

        if (uniqueItems.size() != totalCount) {
            log.warn("온통청년 정책 건수 불일치. API totCount={}, 고유 plcyNo={}", totalCount, uniqueItems.size());
        }
        return List.copyOf(uniqueItems.values());
    }

    private boolean hasClassification(YouthPolicyItem item) {
        return hasText(item.lclsfNm()) && hasText(item.mclsfNm());
    }

    private void persistDetails(List<YouthPolicyItem> items) {
        youthPolicyJpaRepository.deleteAllInBatch();
        youthPolicyJpaRepository.saveAll(items.stream().map(YouthPolicyMapper::toEntity).toList());
    }

    private boolean isCurrentlyOpen(YouthPolicyItem item) {
        if (CLOSED_PERIOD_CODE.equals(item.aplyPrdSeCd())) {
            return false;
        }
        if (!SPECIFIC_PERIOD_CODE.equals(item.aplyPrdSeCd())) {
            return true;
        }

        if (!hasText(item.aplyYmd())) {
            log.warn("온통청년 신청기간이 비어 있어 마감 여부 확인을 생략합니다. plcyNo={}", item.plcyNo());
            return true;
        }

        String[] period = item.aplyYmd().split("~", -1);
        if (period.length != 2) {
            log.warn("온통청년 신청기간 형식을 파싱할 수 없어 마감 여부 확인을 생략합니다. plcyNo={}, aplyYmd={}",
                    item.plcyNo(), item.aplyYmd());
            return true;
        }

        try {
            LocalDate.parse(period[0].trim(), APPLICATION_DATE_FORMAT);
            LocalDate endDate = LocalDate.parse(period[1].trim(), APPLICATION_DATE_FORMAT);
            return !endDate.isBefore(LocalDate.now(KOREA_ZONE));
        } catch (DateTimeParseException e) {
            log.warn("온통청년 신청기간 형식을 파싱할 수 없어 마감 여부 확인을 생략합니다. plcyNo={}, aplyYmd={}",
                    item.plcyNo(), item.aplyYmd());
            return true;
        }
    }

    private EligibilityRule createEligibilityRule(YouthPolicyItem item) {
        EligibilityRule combined = profile -> true;

        // 나이 규칙
        if ("Y".equalsIgnoreCase(item.sprtTrgtAgeLmtYn())) {
            Integer minAge = parseInteger(item.sprtTrgtMinAge(), item.plcyNo(), "sprtTrgtMinAge");
            Integer maxAge = parseInteger(item.sprtTrgtMaxAge(), item.plcyNo(), "sprtTrgtMaxAge");
            if (isUnrestrictedAgeRange(minAge, maxAge)) {
                log.debug("온통청년 나이 최소·최대가 모두 0이므로 나이 제한을 적용하지 않습니다. plcyNo={}",
                        item.plcyNo());
            } else if (minAge != null && maxAge != null) {
                combined = combined.and(new AgeRangeRule(minAge, maxAge));
            }
        }

        // 연소득 규칙
        if (shouldApplyAnnualIncomeRule(item.earnCndSeCd())) {
            BigDecimal minIncome = parseDecimal(item.earnMinAmt(), item.plcyNo(), "earnMinAmt");
            BigDecimal maxIncome = parseDecimal(item.earnMaxAmt(), item.plcyNo(), "earnMaxAmt");
            if (minIncome != null && minIncome.signum() > 0) {
                combined = combined.and(new IncomeFloorRule(minIncome.multiply(TEN_THOUSAND)));
            }
            if (maxIncome != null && maxIncome.signum() > 0) {
                combined = combined.and(new IncomeCeilingRule(maxIncome.multiply(TEN_THOUSAND)));
            }
        }

        // 지역 규칙
        if (hasText(item.zipCd())) {
            Set<String> regionCodes = parseCodes(item.zipCd()).stream()
                    .filter(code -> code.matches("\\d{5}"))
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (regionCodes.isEmpty()) {
                log.warn("온통청년 5자리 지역코드 파싱 실패로 지역 규칙을 생략합니다. plcyNo={}, zipCd={}",
                        item.plcyNo(), item.zipCd());
            } else {
                combined = combined.and(new RegionRule(regionCodes));
            }
        }

        combined = addMarriageRule(combined, item.mrgSttsCd());     // 혼인여부 규칙
        combined = addEmploymentRule(combined, item.jobCd());       // 직업 규칙
        combined = addEducationRule(combined, item.schoolCd());     // 학력 규칙
        return addMajorRule(combined, item.plcyMajorCd());          // 전공 규칙
    }

    private EligibilityRule addMarriageRule(EligibilityRule combined, String rawCodes) {
        if (containsCode(rawCodes, MARRIAGE_UNRESTRICTED_CODE)) {
            return combined;
        }
        Set<MarriageStatus> values = mapCodes(rawCodes, MARRIAGE_CODES, MarriageStatus.class);
        return values.isEmpty() || values.contains(MarriageStatus.ANY)
                ? combined : combined.and(new MarriageStatusRule(values));
    }

    private EligibilityRule addEmploymentRule(EligibilityRule combined, String rawCodes) {
        if (containsCode(rawCodes, EMPLOYMENT_UNRESTRICTED_CODE)) {
            return combined;
        }
        Set<EmploymentStatus> values = mapCodes(rawCodes, EMPLOYMENT_CODES, EmploymentStatus.class);
        return values.isEmpty() || values.contains(EmploymentStatus.ANY)
                ? combined : combined.and(new EmploymentStatusRule(values));
    }

    private EligibilityRule addEducationRule(EligibilityRule combined, String rawCodes) {
        if (containsCode(rawCodes, EDUCATION_UNRESTRICTED_CODE)) {
            return combined;
        }
        Set<EducationLevel> values = mapCodes(rawCodes, EDUCATION_CODES, EducationLevel.class);
        return values.isEmpty() || values.contains(EducationLevel.ANY)
                ? combined : combined.and(new EducationLevelRule(values));
    }

    private EligibilityRule addMajorRule(EligibilityRule combined, String rawCodes) {
        if (containsCode(rawCodes, MAJOR_UNRESTRICTED_CODE)) {
            return combined;
        }
        Set<Major> values = mapCodes(rawCodes, MAJOR_CODES, Major.class);
        return values.isEmpty() || values.contains(Major.ANY)
                ? combined : combined.and(new MajorRule(values));
    }

    private <E extends Enum<E>> Set<E> mapCodes(String rawCodes, Map<String, E> mappings, Class<E> enumType) {
        Set<E> values = EnumSet.noneOf(enumType);
        parseCodes(rawCodes).stream().map(mappings::get).filter(java.util.Objects::nonNull).forEach(values::add);
        return values;
    }

    private Set<String> parseCodes(String rawCodes) {
        if (!hasText(rawCodes)) {
            return Set.of();
        }
        return Arrays.stream(rawCodes.split(","))
                .map(String::trim)
                .filter(this::hasText)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    boolean containsCode(String rawCodes, String expectedCode) {
        return parseCodes(rawCodes).contains(expectedCode);
    }

    boolean isUnrestrictedAgeRange(Integer minAge, Integer maxAge) {
        return Integer.valueOf(0).equals(minAge) && Integer.valueOf(0).equals(maxAge);
    }

    boolean shouldApplyAnnualIncomeRule(String incomeConditionCode) {
        if (INCOME_UNRESTRICTED_CODE.equals(incomeConditionCode)) {
            return false;
        }
        return ANNUAL_INCOME_CODE.equals(incomeConditionCode);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
