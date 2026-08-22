package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleLanguageRegistry;
import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleSetValidator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 실제 seed 파일의 규칙이 규칙 언어에 맞는지 검사한다.
 *
 * <p>기동 시점 검증({@link EligibilityRuleSetSeedInitializer})과 같은 검사를 하지만,
 * DB 없이 돌아가므로 규칙 JSON을 손으로 고친 직후 바로 확인할 수 있다.</p>
 */
class EligibilityRuleSetSeedValidationTest {

    private static final String SEED_PATH = "seed/loan-eligibility-rule-sets.json";

    @Test
    void seed에_담긴_모든_상품_규칙이_규칙_언어에_맞는다() throws IOException {
        ObjectMapper objectMapper = new ObjectMapper();
        EligibilityRuleSetValidator validator = new EligibilityRuleSetValidator(
                new EligibilityRuleLanguageRegistry((lawdCode, regulationType) -> false));

        JsonNode seed;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(SEED_PATH)) {
            assertThat(in).as("seed 파일을 찾을 수 없습니다: %s", SEED_PATH).isNotNull();
            seed = objectMapper.readTree(in);
        }

        assertThat(seed).isNotEmpty();

        List<String> failures = new ArrayList<>();
        for (JsonNode item : seed) {
            String id = item.path("id").asText("(id 없음)");
            validator.validate(item.get("ruleDefinition"))
                    .forEach(error -> failures.add(id + ": " + error));
        }

        assertThat(failures).isEmpty();
    }
}
