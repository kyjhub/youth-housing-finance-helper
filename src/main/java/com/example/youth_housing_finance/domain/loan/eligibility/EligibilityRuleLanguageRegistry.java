package com.example.youth_housing_finance.domain.loan.eligibility;

import com.example.youth_housing_finance.domain.loan.model.ApplicantEmploymentStatus;
import com.example.youth_housing_finance.domain.loan.model.ApplicantMarriageStatus;
import com.example.youth_housing_finance.domain.loan.model.HouseholdRole;
import com.example.youth_housing_finance.domain.loan.model.LegalDongCode;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.OwnedHome;
import com.example.youth_housing_finance.domain.loan.model.OwnedHomeType;
import com.example.youth_housing_finance.domain.loan.model.RegulationType;
import com.example.youth_housing_finance.domain.loan.model.TargetHouseType;
import com.example.youth_housing_finance.domain.loan.model.UrbanAreaStatus;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 대출 자격요건 규칙 JSON 언어(필드/연산자/enum 값)의 단일 소스.
 * {@link JsonLoanEligibilityEvaluator}의 필드 해석 로직과, AI 규칙 추출 프롬프트,
 * 초안 검증기가 모두 이 레지스트리를 통해 동일한 필드 카탈로그를 공유한다.
 */
@Component
@RequiredArgsConstructor
public class EligibilityRuleLanguageRegistry {

    private static final Set<String> NUMBER_OPERATORS = Set.of("EQ", "IN", "LT", "LTE", "GT", "GTE", "BETWEEN");
    private static final Set<String> DATE_OPERATORS = Set.of("EQ", "IN", "LT", "LTE", "GT", "GTE", "BETWEEN", "WITHIN_YEARS");
    private static final Set<String> EQUALITY_OPERATORS = Set.of("EQ", "IN");

    private final RegulatedAreaChecker regulatedAreaChecker;

    private final Map<String, EligibilityFieldDefinition> fields = new LinkedHashMap<>();

    @PostConstruct
    public void init() {
        register("AGE", FieldValueType.NUMBER, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.birthDate() == null
                        ? null
                        : applicant.ageAt(applicationDate));
        register("MARITAL_STATUS", FieldValueType.ENUM, ApplicantMarriageStatus.class, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.maritalStatus());
        register("MARRIAGE_DURATION_MONTHS", FieldValueType.NUMBER, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.marriageDurationMonths());
        register("CURRENT_HOUSEHOLD_ROLE", FieldValueType.ENUM, HouseholdRole.class, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.householdRole());
        register("IS_SINGLE_HOUSEHOLD_HEAD", FieldValueType.BOOLEAN, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.singleHouseholdHead());
        register("ALL_HOUSEHOLD_MEMBERS_HOMELESS", FieldValueType.BOOLEAN, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.allHouseholdMembersHomeless());
        register("ANNUAL_INCOME", FieldValueType.NUMBER, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.annualIncome());
        register("IS_DUAL_INCOME_HOUSEHOLD", FieldValueType.BOOLEAN, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.dualIncomeHousehold());
        register("EMPLOYMENT_STATUS", FieldValueType.ENUM, ApplicantEmploymentStatus.class, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.employmentStatus());
        register("EMPLOYMENT_DURATION_MONTHS", FieldValueType.NUMBER, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.employmentDurationMonths());
        register("NET_ASSET", FieldValueType.NUMBER, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.netAsset());
        register("CHILD_COUNT", FieldValueType.NUMBER, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.childCount());
        register("YOUNGEST_CHILD_BIRTH_DATE", FieldValueType.DATE, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.youngestChildBirthDate());
        register("OWNED_HOME_COUNT", FieldValueType.NUMBER, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> applicant.ownedHomes() == null
                        ? null
                        : applicant.ownedHomes().size());
        register("OWNED_HOME_TYPE", FieldValueType.ENUM, OwnedHomeType.class, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> soleOwnedHome(applicant) == null
                        ? null
                        : soleOwnedHome(applicant).homeType());
        register("OWNED_HOME_PRICE", FieldValueType.NUMBER, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> soleOwnedHome(applicant) == null
                        ? null
                        : soleOwnedHome(applicant).price());
        register("OWNED_HOME_PURCHASE_DATE", FieldValueType.DATE, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> soleOwnedHome(applicant) == null
                        ? null
                        : soleOwnedHome(applicant).purchaseDate());
        register("OWNED_HOME_IS_SPECULATIVE_OR_OVERHEATED_AREA", FieldValueType.BOOLEAN, null, FieldScope.APPLICANT,
                (applicant, scenario, applicationDate) -> isSoleOwnedHomeInSpeculativeOrOverheatedArea(applicant));
        register("TARGET_HOUSE_TYPE", FieldValueType.ENUM, TargetHouseType.class, FieldScope.TARGET_HOUSE,
                (applicant, scenario, applicationDate) -> scenario == null ? null : scenario.targetHouseType());
        register("TARGET_HOUSE_DEPOSIT", FieldValueType.NUMBER, null, FieldScope.TARGET_HOUSE,
                (applicant, scenario, applicationDate) -> scenario == null ? null : scenario.deposit());
        register("TARGET_HOUSE_MONTHLY_RENT", FieldValueType.NUMBER, null, FieldScope.TARGET_HOUSE,
                (applicant, scenario, applicationDate) -> scenario == null ? null : scenario.monthlyRent());
        register("TARGET_HOUSE_EXCLUSIVE_AREA", FieldValueType.NUMBER, null, FieldScope.TARGET_HOUSE,
                (applicant, scenario, applicationDate) -> scenario == null ? null : scenario.exclusiveArea());
        register("TARGET_HOUSE_URBAN_AREA_STATUS", FieldValueType.ENUM, UrbanAreaStatus.class, FieldScope.TARGET_HOUSE,
                (applicant, scenario, applicationDate) -> scenario == null ? null : scenario.targetHouseUrbanAreaStatus());
        register("TARGET_HOUSE_IS_METROPOLITAN", FieldValueType.BOOLEAN, null, FieldScope.TARGET_HOUSE,
                (applicant, scenario, applicationDate) -> scenario == null ? null : isMetropolitan(scenario.desiredRegion()));
        register("TARGET_HOUSE_IS_EUP_MYEON", FieldValueType.BOOLEAN, null, FieldScope.TARGET_HOUSE,
                (applicant, scenario, applicationDate) -> scenario == null ? null : isEupMyeon(scenario.desiredRegion()));
    }

    private void register(
            String field,
            FieldValueType valueType,
            Class<? extends Enum<?>> enumType,
            FieldScope scope,
            EligibilityFieldDefinition.FieldResolver resolver
    ) {
        Set<String> allowedOperators = switch (valueType) {
            case NUMBER -> NUMBER_OPERATORS;
            case DATE -> DATE_OPERATORS;
            case BOOLEAN, ENUM, STRING -> EQUALITY_OPERATORS;
        };
        fields.put(field, new EligibilityFieldDefinition(field, valueType, enumType, allowedOperators, scope, resolver));
    }

    public EligibilityFieldDefinition fieldDefinition(String field) {
        EligibilityFieldDefinition definition = fields.get(field);
        if (definition == null) {
            throw new IllegalArgumentException("잘못된 대출 자격요건 규칙: 지원하지 않는 규칙 필드입니다: " + field);
        }
        return definition;
    }

    public Map<String, EligibilityFieldDefinition> allFieldDefinitions() {
        return Map.copyOf(fields);
    }

    private static OwnedHome soleOwnedHome(LoanApplicantProfile applicant) {
        if (applicant.ownedHomes() == null || applicant.ownedHomes().size() != 1) {
            return null;
        }
        return applicant.ownedHomes().getFirst();
    }

    private Boolean isSoleOwnedHomeInSpeculativeOrOverheatedArea(LoanApplicantProfile applicant) {
        OwnedHome ownedHome = soleOwnedHome(applicant);
        if (ownedHome == null || ownedHome.lawdCode() == null) {
            return null;
        }
        return regulatedAreaChecker.isRegulated(ownedHome.lawdCode(), RegulationType.SPECULATIVE_DISTRICT)
                || regulatedAreaChecker.isRegulated(ownedHome.lawdCode(), RegulationType.SPECULATIVE_OVERHEATED_DISTRICT);
    }

    private static Boolean isMetropolitan(LegalDongCode region) {
        if (region == null || region.code() == null || region.code().length() < 2) {
            return null;
        }
        String sidoCode = region.code().substring(0, 2);
        return switch (sidoCode) {
            case "11", "28", "41" -> true;
            default -> false;
        };
    }

    private static Boolean isEupMyeon(LegalDongCode region) {
        if (region == null || region.name() == null || region.name().isBlank()) {
            return null;
        }
        for (String part : region.name().trim().split("\\s+")) {
            if (part.endsWith("읍") || part.endsWith("면")) {
                return true;
            }
        }
        return false;
    }
}
