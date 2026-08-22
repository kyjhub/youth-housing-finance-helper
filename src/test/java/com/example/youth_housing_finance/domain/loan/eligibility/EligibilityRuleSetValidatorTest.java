package com.example.youth_housing_finance.domain.loan.eligibility;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 규칙 트리는 {@code seed/loan-eligibility-rule-sets.json}의 실제 규칙 형태를 따른다.
 */
class EligibilityRuleSetValidatorTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private EligibilityRuleSetValidator validator;

    @BeforeEach
    void setUp() {
        validator = new EligibilityRuleSetValidator(
                new EligibilityRuleLanguageRegistry((lawdCode, regulationType) -> false));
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
                """));

        assertThat(errors).isEmpty();
    }

    @Test
    void 레지스트리에_없는_필드는_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"CREDIT_SCORE","operator":"GTE","expectedValue":700}
                """));

        assertThat(errors).anyMatch(error -> error.contains("CREDIT_SCORE"));
    }

    @Test
    void 숫자_날짜_필드에는_LT를_쓸_수_있다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"AGE","operator":"LT","expectedValue":25},
                {"type":"CONDITION","field":"YOUNGEST_CHILD_BIRTH_DATE","operator":"LT","expectedValue":"2024-01-01"}
                """));

        assertThat(errors).isEmpty();
    }

    @Test
    void enum_필드에는_LT를_쓸_수_없다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"MARITAL_STATUS","operator":"LT","expectedValue":"SINGLE"}
                """));

        assertThat(errors).anyMatch(error -> error.contains("MARITAL_STATUS") && error.contains("연산자"));
    }

    @Test
    void 실재하지_않는_enum_값은_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"CURRENT_HOUSEHOLD_ROLE","operator":"EQ","expectedValue":"LANDLORD"}
                """));

        assertThat(errors).anyMatch(error -> error.contains("CURRENT_HOUSEHOLD_ROLE"));
    }

    @Test
    void BETWEEN에_min_max_객체가_아니면_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"AGE","operator":"BETWEEN","expectedValue":34}
                """));

        assertThat(errors).anyMatch(error -> error.contains("AGE") && error.contains("BETWEEN"));
    }

    @Test
    void 잘못된_날짜_형식은_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"YOUNGEST_CHILD_BIRTH_DATE","operator":"LTE","expectedValue":"2024-13-99"}
                """));

        assertThat(errors).anyMatch(error -> error.contains("YOUNGEST_CHILD_BIRTH_DATE"));
    }

    @Test
    void NOT_노드의_자식이_두_개면_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"NOT","children":[
                  {"type":"CONDITION","field":"AGE","operator":"GTE","expectedValue":19},
                  {"type":"CONDITION","field":"AGE","operator":"LTE","expectedValue":34}
                ]}
                """));

        assertThat(errors).anyMatch(error -> error.contains("NOT"));
    }

    @Test
    void 알_수_없는_노드_타입은_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"XOR","children":[
                  {"type":"CONDITION","field":"AGE","operator":"GTE","expectedValue":19}
                ]}
                """));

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
                """));

        assertThat(errors).anyMatch(error -> error.contains("APPLICANT"));
    }

    /**
     * 조용히 틀리는 유형. 신청자 전용 평가는 scenario를 null로 두고 APPLICANT 묶음만 평가하므로,
     * 그 안의 대상주택 필드는 예외 없이 UNKNOWN으로 풀려 사전 진단을 무력화한다.
     */
    @Test
    void 신청자_묶음에_대상주택_필드가_있으면_오류다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"TARGET_HOUSE_DEPOSIT","operator":"LTE","expectedValue":300000000}
                """));

        assertThat(errors).anyMatch(error -> error.contains("TARGET_HOUSE_DEPOSIT"));
    }

    @Test
    void 신청자_묶음_안에_중첩된_묶음도_같은_검사를_받는다() throws JsonProcessingException {
        List<String> errors = validator.validate(rule("""
                {"type":"ALL_OF","children":[
                  {"type":"ALL_OF","category":"APPLICANT","children":[
                    {"type":"ANY_OF","category":"INCOME","children":[
                      {"type":"CONDITION","field":"ANNUAL_INCOME","operator":"LTE","expectedValue":50000000},
                      {"type":"CONDITION","field":"TARGET_HOUSE_DEPOSIT","operator":"LTE","expectedValue":300000000}
                    ]}
                  ]}
                ]}
                """));

        assertThat(errors).anyMatch(error -> error.contains("TARGET_HOUSE_DEPOSIT"));
    }

    /**
     * 반대 방향은 정상이다. 신청자 속성이 주택 한도를 완화하는 규정(만 25세 이상이면 85㎡까지,
     * 자녀 2명 이상이면 보증금 4억까지)은 실제 seed가 쓰는 패턴이다.
     */
    @Test
    void 대상주택_묶음_안의_신청자_필드는_정상이다() throws JsonProcessingException {
        List<String> errors = validator.validate(rule("""
                {"type":"ALL_OF","children":[
                  {"type":"ALL_OF","category":"APPLICANT","children":[
                    {"type":"CONDITION","field":"ANNUAL_INCOME","operator":"LTE","expectedValue":50000000}
                  ]},
                  {"type":"ALL_OF","category":"TARGET_HOUSE","children":[
                    {"type":"ANY_OF","category":"AREA","children":[
                      {"type":"CONDITION","field":"TARGET_HOUSE_EXCLUSIVE_AREA","operator":"LTE","expectedValue":60},
                      {"type":"ALL_OF","children":[
                        {"type":"CONDITION","field":"AGE","operator":"GTE","expectedValue":25},
                        {"type":"CONDITION","field":"TARGET_HOUSE_EXCLUSIVE_AREA","operator":"LTE","expectedValue":85}
                      ]}
                    ]}
                  ]}
                ]}
                """));

        assertThat(errors).isEmpty();
    }

    @Test
    void 규칙_정의가_비어있으면_오류다() {
        assertThat(validator.validate(null)).anyMatch(error -> error.contains("규칙 정의"));
    }

    @Test
    void 오류가_여러_개면_모두_모아서_반환한다() throws JsonProcessingException {
        List<String> errors = validator.validate(applicantOnly("""
                {"type":"CONDITION","field":"CREDIT_SCORE","operator":"GTE","expectedValue":700},
                {"type":"CONDITION","field":"MARITAL_STATUS","operator":"EQ","expectedValue":"DIVORCED_TWICE"}
                """));

        assertThat(errors).hasSizeGreaterThanOrEqualTo(2);
    }

    /** 최상위 ALL_OF + APPLICANT 묶음 껍데기를 씌워 조건만 검사하기 쉽게 만든다. */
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
