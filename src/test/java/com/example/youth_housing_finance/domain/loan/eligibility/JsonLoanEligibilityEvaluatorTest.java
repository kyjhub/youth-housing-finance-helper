package com.example.youth_housing_finance.domain.loan.eligibility;

import com.example.youth_housing_finance.domain.loan.model.EligibilityRuleSet;
import com.example.youth_housing_finance.domain.loan.model.HouseholdRole;
import com.example.youth_housing_finance.domain.loan.model.LegalDongCode;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.example.youth_housing_finance.domain.loan.model.OwnedHome;
import com.example.youth_housing_finance.domain.loan.model.OwnedHomeType;
import com.example.youth_housing_finance.domain.loan.model.TargetHouseType;
import com.example.youth_housing_finance.domain.loan.model.UrbanAreaStatus;
import com.example.youth_housing_finance.domain.model.LawdCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class JsonLoanEligibilityEvaluatorTest {

    private final JsonLoanEligibilityEvaluator evaluator = new JsonLoanEligibilityEvaluator(
            new EligibilityRuleLanguageRegistry((lawdCode, regulationType) -> false));
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void enumUnknownValueIsEvaluatedAsUnknown() throws JsonProcessingException {
        LoanEligibilityDecision decision = evaluator.evaluate(
                emptyApplicant(),
                scenarioWith(UrbanAreaStatus.UNKNOWN),
                urbanAreaRuleSet(),
                LocalDate.of(2026, 7, 29));

        assertThat(decision.status()).isEqualTo(EvaluationStatus.UNKNOWN);
        assertThat(decision.categoryResults())
                .containsEntry("TARGET_HOUSE", EvaluationStatus.UNKNOWN);
    }

    @Test
    void knownEnumValueIsComparedNormally() throws JsonProcessingException {
        LoanEligibilityDecision decision = evaluator.evaluate(
                emptyApplicant(),
                scenarioWith(UrbanAreaStatus.NON_URBAN),
                urbanAreaRuleSet(),
                LocalDate.of(2026, 7, 29));

        assertThat(decision.status()).isEqualTo(EvaluationStatus.PASS);
        assertThat(decision.categoryResults())
                .containsEntry("TARGET_HOUSE", EvaluationStatus.PASS);
    }

    @Test
    void apartmentTargetHouseTypeIsComparedNormally()
            throws JsonProcessingException {
        LoanEligibilityDecision decision = evaluator.evaluate(
                emptyApplicant(),
                scenarioWith(TargetHouseType.APARTMENT),
                targetHouseTypeRuleSet(),
                LocalDate.of(2026, 7, 29));

        assertThat(decision.status()).isEqualTo(EvaluationStatus.PASS);
        assertThat(decision.categoryResults())
                .containsEntry("TARGET_HOUSE", EvaluationStatus.PASS);
    }

    @Test
    void restrictedExpensiveApartmentPurchasedAfterCutoffIsRejected()
            throws IOException {
        JsonLoanEligibilityEvaluator regulatedAreaEvaluator =
                new JsonLoanEligibilityEvaluator(
                        new EligibilityRuleLanguageRegistry((lawdCode, regulationType) -> true));

        LoanEligibilityDecision decision = regulatedAreaEvaluator.evaluate(
                applicantWithOneHome(new OwnedHome(
                        null,
                        null,
                        LawdCode.LAWD_11680,
                        OwnedHomeType.APARTMENT,
                        new BigDecimal("400000000"),
                        LocalDate.of(2021, 1, 1))),
                metropolitanScenario(new BigDecimal("600000000")),
                wooriJeonseRuleSet(),
                LocalDate.of(2026, 7, 29));

        assertThat(decision.status()).isEqualTo(EvaluationStatus.FAIL);
    }

    @Test
    void apartmentAtThreeHundredMillionWonIsNotRejected()
            throws IOException {
        JsonLoanEligibilityEvaluator regulatedAreaEvaluator =
                new JsonLoanEligibilityEvaluator(
                        new EligibilityRuleLanguageRegistry((lawdCode, regulationType) -> true));

        LoanEligibilityDecision decision = regulatedAreaEvaluator.evaluate(
                applicantWithOneHome(new OwnedHome(
                        null,
                        null,
                        LawdCode.LAWD_11680,
                        OwnedHomeType.APARTMENT,
                        new BigDecimal("300000000"),
                        LocalDate.of(2021, 1, 1))),
                metropolitanScenario(new BigDecimal("600000000")),
                wooriJeonseRuleSet(),
                LocalDate.of(2026, 7, 29));

        assertThat(decision.status()).isEqualTo(EvaluationStatus.PASS);
    }

    @Test
    void newbornLoanIsRejectedWhenApplicantHasNoBornChild()
            throws IOException {
        LoanEligibilityDecision decision = evaluator.evaluate(
                newbornApplicant(0, null),
                newbornRuleSet(),
                LocalDate.of(2026, 8, 1));

        assertThat(decision.status()).isEqualTo(EvaluationStatus.FAIL);
    }

    @Test
    void newbornLoanApplicantRulePassesWithRecentlyBornChild()
            throws IOException {
        LoanEligibilityDecision decision = evaluator.evaluate(
                newbornApplicant(1, LocalDate.of(2025, 8, 1)),
                newbornRuleSet(),
                LocalDate.of(2026, 8, 1));

        assertThat(decision.status()).isEqualTo(EvaluationStatus.PASS);
    }

    @Test
    void ltIsExclusiveWhileLteIsInclusiveAtTheSameBoundary() throws JsonProcessingException {
        // 생년월일 1990-01-01, 평가일 2025-01-01 이므로 만 35세
        LocalDate applicationDate = LocalDate.of(2025, 1, 1);

        assertThat(evaluator.evaluate(emptyApplicant(), ageRuleSet("LT", 35), applicationDate).status())
                .isEqualTo(EvaluationStatus.FAIL);
        assertThat(evaluator.evaluate(emptyApplicant(), ageRuleSet("LTE", 35), applicationDate).status())
                .isEqualTo(EvaluationStatus.PASS);
    }

    @Test
    void ltPassesBelowTheBoundary() throws JsonProcessingException {
        LoanEligibilityDecision decision = evaluator.evaluate(
                emptyApplicant(), ageRuleSet("LT", 36), LocalDate.of(2025, 1, 1));

        assertThat(decision.status()).isEqualTo(EvaluationStatus.PASS);
    }

    @Test
    void ltOnMissingValueIsUnknownNotFail() throws JsonProcessingException {
        LoanApplicantProfile withoutBirthDate = new LoanApplicantProfile(
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, List.of(), null, Set.of());

        LoanEligibilityDecision decision = evaluator.evaluate(
                withoutBirthDate, ageRuleSet("LT", 35), LocalDate.of(2025, 1, 1));

        assertThat(decision.status()).isEqualTo(EvaluationStatus.UNKNOWN);
    }

    private EligibilityRuleSet ageRuleSet(String operator, int expectedValue)
            throws JsonProcessingException {
        JsonNode ruleDefinition = objectMapper.readTree("""
                {
                  "type": "ALL_OF",
                  "children": [
                    {
                      "type": "ALL_OF",
                      "category": "APPLICANT",
                      "children": [
                        {"type": "CONDITION", "field": "AGE", "operator": "%s", "expectedValue": %d}
                      ]
                    }
                  ]
                }
                """.formatted(operator, expectedValue));

        return new EligibilityRuleSet("age-rule-v1", "TEST_PRODUCT", 1, Set.of(), ruleDefinition, "");
    }

    private EligibilityRuleSet urbanAreaRuleSet()
            throws JsonProcessingException {
        JsonNode ruleDefinition = objectMapper.readTree("""
                {
                  "type": "ALL_OF",
                  "children": [
                    {
                      "type": "ALL_OF",
                      "category": "TARGET_HOUSE",
                      "children": [
                        {
                          "type": "CONDITION",
                          "field": "TARGET_HOUSE_URBAN_AREA_STATUS",
                          "operator": "EQ",
                          "expectedValue": "NON_URBAN"
                        }
                      ]
                    }
                  ]
                }
                """);

        return new EligibilityRuleSet(
                "test-rule-v1",
                "TEST_PRODUCT",
                1,
                Set.of(),
                ruleDefinition,
                "");
    }

    private EligibilityRuleSet targetHouseTypeRuleSet()
            throws JsonProcessingException {
        JsonNode ruleDefinition = objectMapper.readTree("""
                {
                  "type": "ALL_OF",
                  "children": [
                    {
                      "type": "ALL_OF",
                      "category": "TARGET_HOUSE",
                      "children": [
                        {
                          "type": "CONDITION",
                          "field": "TARGET_HOUSE_TYPE",
                          "operator": "EQ",
                          "expectedValue": "APARTMENT"
                        }
                      ]
                    }
                  ]
                }
                """);

        return new EligibilityRuleSet(
                "target-house-type-test-rule-v1",
                "TEST_PRODUCT",
                1,
                Set.of(),
                ruleDefinition,
                "");
    }

    private LoanApplicantProfile emptyApplicant() {
        return applicant(false, List.of());
    }

    private LoanApplicantProfile applicantWithOneHome(OwnedHome ownedHome) {
        return applicant(false, List.of(ownedHome));
    }

    private LoanApplicantProfile applicant(
            Boolean allHouseholdMembersHomeless,
            List<OwnedHome> ownedHomes
    ) {
        return new LoanApplicantProfile(
                null,
                LocalDate.of(1990, 1, 1),
                null,
                null,
                null,
                null,
                allHouseholdMembersHomeless,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                ownedHomes,
                null,
                Set.of());
    }

    private EligibilityRuleSet wooriJeonseRuleSet() throws IOException {
        return ruleSet("WOORI_JEONSE_HF_GUARANTEE");
    }

    private EligibilityRuleSet newbornRuleSet() throws IOException {
        return ruleSet("NHUF_NEWBORN_SPECIAL_BEOTIMOK");
    }

    private EligibilityRuleSet ruleSet(String productId) throws IOException {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(
                "seed/loan-eligibility-rule-sets.json")) {
            if (input == null) {
                throw new IllegalStateException("대출 규칙 Seed를 찾을 수 없습니다");
            }
            JsonNode items = objectMapper.readTree(input);
            for (JsonNode item : items) {
                if (productId.equals(item.path("productId").asText())) {
                    return new EligibilityRuleSet(
                            item.path("id").asText(),
                            item.path("productId").asText(),
                            item.path("version").asInt(),
                            Set.of(LoanHousingType.JEONSE),
                            item.path("ruleDefinition"),
                            item.path("cautionText").asText());
                }
            }
        }
        throw new IllegalStateException("대출 규칙을 찾을 수 없습니다: " + productId);
    }

    private LoanApplicantProfile newbornApplicant(
            int childCount,
            LocalDate youngestChildBirthDate
    ) {
        return new LoanApplicantProfile(
                null,
                LocalDate.of(1990, 1, 1),
                null,
                null,
                HouseholdRole.HEAD,
                true,
                true,
                new BigDecimal("50000000"),
                false,
                null,
                null,
                null,
                new BigDecimal("10000000"),
                childCount,
                youngestChildBirthDate,
                List.of(),
                false,
                Set.of());
    }

    private LoanApplicationScenario metropolitanScenario(BigDecimal deposit) {
        return new LoanApplicationScenario(
                null,
                null,
                null,
                LoanHousingType.JEONSE,
                null,
                new LegalDongCode("1168010100", "서울특별시 강남구 역삼동"),
                null,
                deposit,
                null,
                BigDecimal.ZERO,
                null,
                null,
                null);
    }

    private LoanApplicationScenario scenarioWith(
            UrbanAreaStatus urbanAreaStatus
    ) {
        return new LoanApplicationScenario(
                null, // id
                null, // applicantProfileId
                null, // contractType
                null, // housingType
                null, // targetHouseType
                null, // desiredRegion
                urbanAreaStatus,
                null, // deposit
                null, // depositIncreaseAmount
                null, // monthlyRent
                null, // exclusiveArea
                null, // requestedLoanAmount
                null  // createdAt
        );
    }

    private LoanApplicationScenario scenarioWith(
            TargetHouseType targetHouseType
    ) {
        return new LoanApplicationScenario(
                null, // id
                null, // applicantProfileId
                null, // contractType
                null, // housingType
                targetHouseType,
                null, // desiredRegion
                null, // targetHouseUrbanAreaStatus
                null, // deposit
                null, // depositIncreaseAmount
                null, // monthlyRent
                null, // exclusiveArea
                null, // requestedLoanAmount
                null  // createdAt
        );
    }
}
