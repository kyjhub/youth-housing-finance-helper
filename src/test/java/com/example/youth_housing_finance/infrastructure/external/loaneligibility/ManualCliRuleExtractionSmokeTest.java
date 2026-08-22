package com.example.youth_housing_finance.infrastructure.external.loaneligibility;

import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleDraftValidator;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleExtractionResult;
import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleLanguageRegistry;
import com.example.youth_housing_finance.domain.loan.eligibility.JsonLoanEligibilityEvaluator;
import com.example.youth_housing_finance.domain.loan.eligibility.RegulatedAreaChecker;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * 로컬 Claude Code CLI(Pro 구독)로 실제 공식 페이지를 읽어 자격요건 규칙 초안을 뽑아보고,
 * 그 결과를 검증기에 그대로 통과시켜 보는 수동 스모크 테스트.
 *
 * <p>Anthropic API 크레딧 없이 프롬프트·규칙 언어·검증기가 실제 페이지에 대해 동작하는지
 * 눈으로 확인하는 용도다. 초안 저장(DB)까지는 하지 않는다.</p>
 *
 * <p>실행하려면 {@code claude}가 PATH에 있고 로그인돼 있어야 한다.
 * {@code ./gradlew test}에 포함되면 실행할 때마다 실제 모델을 호출하고 구독 사용량을 쓰므로
 * {@code @Disabled} 처리한다. 직접 확인할 때만 애너테이션을 잠시 지우고 실행할 것.</p>
 *
 * <p>주의: CLI는 API의 {@code tool_choice}처럼 출력 스키마를 강제하지 못한다.
 * 여기서 통과했다고 운영 경로({@link ClaudeEligibilityRuleExtractor})가 같은 결과를 낸다고
 * 단정할 수 없다 — 자세한 차이는 {@link ClaudeCliEligibilityRuleExtractor} 주석 참고.</p>
 */
@Disabled("로컬 Claude CLI로 실제 공식 페이지를 읽는 수동 스모크 테스트. 필요할 때만 애너테이션을 지우고 실행할 것.")
class ManualCliRuleExtractionSmokeTest {

    /** 주택도시기금 청년전용 버팀목전세자금 공식 안내 페이지. */
    private static final String OFFICIAL_URL = "https://nhuf.molit.go.kr/FP/FP05/FP0502/FP05020301.jsp";

    @Test
    void 공식_페이지에서_뽑은_초안이_검증기를_통과하는지_확인한다() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        RegulatedAreaChecker checker = (lawdCode, regulationType) -> false;

        EligibilityRuleLanguageRegistry registry = new EligibilityRuleLanguageRegistry(checker);
        registry.init();

        ClaudeCliEligibilityRuleExtractor extractor =
                new ClaudeCliEligibilityRuleExtractor(objectMapper, "sonnet");

        EligibilityRuleExtractionResult result = extractor.extract(OFFICIAL_URL, registry);

        System.out.println("=== 모델 ===");
        System.out.println(result.aiModel());
        System.out.println("=== 지원 주거유형 ===");
        System.out.println(result.supportedHousingTypes());
        System.out.println("=== cautionText ===");
        System.out.println(result.cautionText());
        System.out.println("=== 규칙 트리 ===");
        System.out.println(objectMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsString(result.ruleDefinition()));
        System.out.println("=== 규칙 언어로 표현하지 못한 조건 ===");
        result.unsupportedConditions()
                .forEach(condition -> System.out.println(
                        "  - [" + condition.reviewType() + "] " + condition.sourceText()
                                + "  (" + condition.reason() + ")"));

        EligibilityRuleDraftValidator validator = new EligibilityRuleDraftValidator(
                registry, new JsonLoanEligibilityEvaluator(checker));
        List<String> errors = validator.validate(result.ruleDefinition(), result.cautionText());

        System.out.println("=== 검증 결과 ===");
        if (errors.isEmpty()) {
            System.out.println("  통과 (VALIDATED로 저장될 초안)");
        } else {
            System.out.println("  실패 (VALIDATION_FAILED로 저장될 초안)");
            errors.forEach(error -> System.out.println("  - " + error));
        }
    }
}
