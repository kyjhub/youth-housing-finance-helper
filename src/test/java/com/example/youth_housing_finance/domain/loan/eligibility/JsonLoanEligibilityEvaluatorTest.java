package com.example.youth_housing_finance.domain.loan.eligibility;

import com.example.youth_housing_finance.domain.loan.model.EligibilityRuleSet;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.UrbanAreaStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class JsonLoanEligibilityEvaluatorTest {

    private final JsonLoanEligibilityEvaluator evaluator =
            new JsonLoanEligibilityEvaluator();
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

    private LoanApplicantProfile emptyApplicant() {
        return new LoanApplicantProfile(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                Set.of());
    }

    private LoanApplicationScenario scenarioWith(
            UrbanAreaStatus urbanAreaStatus
    ) {
        return new LoanApplicationScenario(
                null,
                null,
                null,
                null,
                null,
                null,
                urbanAreaStatus,
                null,
                null,
                null,
                null,
                null,
                null);
    }
}
