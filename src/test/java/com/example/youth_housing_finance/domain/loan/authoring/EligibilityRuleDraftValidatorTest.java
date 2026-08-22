package com.example.youth_housing_finance.domain.loan.authoring;

import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleLanguageRegistry;
import com.example.youth_housing_finance.domain.loan.eligibility.JsonLoanEligibilityEvaluator;
import com.example.youth_housing_finance.domain.loan.eligibility.RegulatedAreaChecker;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 검증기는 Claude를 호출하지 않는 순수 로직이므로 외부 의존 없이 단위 테스트한다.
 * 규칙 트리는 {@code seed/loan-eligibility-rule-sets.json}의 실제 규칙 형태를 따른다.
 */
class EligibilityRuleDraftValidatorTest {

    private static final String VALID_CAUTION = "중복대출, 임대차계약, 신용도 등 추가 조건은 공식 안내에서 확인해야 합니다.";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private EligibilityRuleDraftValidator validator;

    @BeforeEach
    void setUp() {
        RegulatedAreaChecker checker = (lawdCode, regulationType) -> false;
        EligibilityRuleLanguageRegistry registry = new EligibilityRuleLanguageRegistry(checker);
        registry.init();
        validator = new EligibilityRuleDraftValidator(registry, new JsonLoanEligibilityEvaluator(checker));
    }

    @Test
    void 실제_seed_규칙과_같은_형태의_트리는_오류가_없다() throws JsonProcessingException {
        List<String> errors = validator.validate(rule("""
                {"type":"ALL_OF","children":[
                  {"type":"ALL_OF","category":"APPLICANT","children":[
                    {"type":"CONDITION","field":"AGE","operator":"BETWEEN","expectedValue":{"min":19,"max":34}},
                    {"type":"CONDITION","field":"ANNUAL_INCOME","operator":"LTE","expectedValue":50000000},
                    {"type":"CONDITION","field":"CURRENT_HOUSEHOLD_ROLE","operator":"IN","expectedValue":["HEAD","EXPECTED_HEAD"]}
                  ]},
                  {"type":"ALL_OF","category":"TARGET_HOUSE","children":[
                    {"type":"CONDITION","field":"TARGET_HOUSE_DEPOSIT","operator":"LTE","expectedValue":300000000}
                  ]}
                ]}
                """), VALID_CAUTION);

        assertThat(errors).isEmpty();
    }

    @Test
    void cautionText가_비어있으면_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"AGE","operator":"BETWEEN","expectedValue":{"min":19,"max":34}}
                """), "   ");

        assertThat(errors).anyMatch(error -> error.contains("cautionText"));
    }

    @Test
    void 레지스트리에_없는_필드는_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"CREDIT_SCORE","operator":"GTE","expectedValue":700}
                """), VALID_CAUTION);

        assertThat(errors).anyMatch(error -> error.contains("CREDIT_SCORE"));
    }

    @Test
    void 숫자_날짜_필드에는_LT를_쓸_수_있다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"AGE","operator":"LT","expectedValue":25},
                {"type":"CONDITION","field":"YOUNGEST_CHILD_BIRTH_DATE","operator":"LT","expectedValue":"2024-01-01"}
                """), VALID_CAUTION);

        assertThat(errors).isEmpty();
    }

    @Test
    void enum_필드에는_LT를_쓸_수_없다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"MARITAL_STATUS","operator":"LT","expectedValue":"SINGLE"}
                """), VALID_CAUTION);

        assertThat(errors).anyMatch(error -> error.contains("MARITAL_STATUS") && error.contains("연산자"));
    }

    @Test
    void 필드에_허용되지_않는_연산자는_오류다() throws JsonProcessingException {
        // MARITAL_STATUS는 ENUM이라 EQ/IN만 허용되고 LTE는 쓸 수 없다
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"MARITAL_STATUS","operator":"LTE","expectedValue":"SINGLE"}
                """), VALID_CAUTION);

        assertThat(errors).anyMatch(error -> error.contains("MARITAL_STATUS") && error.contains("연산자"));
    }

    @Test
    void 실재하지_않는_enum_값은_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"CURRENT_HOUSEHOLD_ROLE","operator":"EQ","expectedValue":"LANDLORD"}
                """), VALID_CAUTION);

        assertThat(errors).anyMatch(error -> error.contains("CURRENT_HOUSEHOLD_ROLE"));
    }

    @Test
    void BETWEEN에_min_max_객체가_아니면_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"AGE","operator":"BETWEEN","expectedValue":34}
                """), VALID_CAUTION);

        assertThat(errors).anyMatch(error -> error.contains("AGE") && error.contains("BETWEEN"));
    }

    @Test
    void NOT_노드의_자식이_두_개면_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"NOT","children":[
                  {"type":"CONDITION","field":"AGE","operator":"GTE","expectedValue":19},
                  {"type":"CONDITION","field":"AGE","operator":"LTE","expectedValue":34}
                ]}
                """), VALID_CAUTION);

        assertThat(errors).anyMatch(error -> error.contains("NOT"));
    }

    @Test
    void 알_수_없는_노드_타입은_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"XOR","children":[
                  {"type":"CONDITION","field":"AGE","operator":"GTE","expectedValue":19}
                ]}
                """), VALID_CAUTION);

        assertThat(errors).anyMatch(error -> error.contains("XOR"));
    }

    @Test
    void 최상위에_APPLICANT_카테고리가_없으면_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(rule("""
                {"type":"ALL_OF","children":[
                  {"type":"ALL_OF","category":"TARGET_HOUSE","children":[
                    {"type":"CONDITION","field":"TARGET_HOUSE_DEPOSIT","operator":"LTE","expectedValue":300000000}
                  ]}
                ]}
                """), VALID_CAUTION);

        assertThat(errors).anyMatch(error -> error.contains("APPLICANT"));
    }

    @Test
    void APPLICANT_묶음에_대상주택_필드가_있으면_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"TARGET_HOUSE_DEPOSIT","operator":"LTE","expectedValue":300000000}
                """), VALID_CAUTION);

        assertThat(errors).anyMatch(error -> error.contains("TARGET_HOUSE_DEPOSIT"));
    }

    @Test
    void 규칙_정의가_비어있으면_오류다() {
        List<String> errors = validator.validate(null, VALID_CAUTION);

        assertThat(errors).anyMatch(error -> error.contains("규칙 정의"));
    }

    @Test
    void 오류가_여러_개면_모두_모아서_반환한다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"CREDIT_SCORE","operator":"GTE","expectedValue":700}
                """), null);

        assertThat(errors).hasSizeGreaterThanOrEqualTo(2);
        assertThat(errors).anyMatch(error -> error.contains("cautionText"));
        assertThat(errors).anyMatch(error -> error.contains("CREDIT_SCORE"));
    }

    /** 최상위 ALL_OF + APPLICANT 묶음 껍데기를 씌워 조건 하나만 검사하기 쉽게 만든다. */
    private JsonNode applicantOnly(String conditionJson) throws JsonProcessingException {
        return rule("""
                {"type":"ALL_OF","children":[
                  {"type":"ALL_OF","category":"APPLICANT","children":[%s]}
                ]}
                """.formatted(conditionJson));
    }

    private JsonNode rule(String json) throws JsonProcessingException {
        return objectMapper.readTree(json);
    }
}
