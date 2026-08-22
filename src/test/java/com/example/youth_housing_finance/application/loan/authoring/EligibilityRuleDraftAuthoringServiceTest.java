package com.example.youth_housing_finance.application.loan.authoring;

import com.example.youth_housing_finance.domain.loan.authoring.DraftStatus;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleDraft;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleDraftValidator;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleExtractionResult;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleExtractor;
import com.example.youth_housing_finance.domain.loan.authoring.UnsupportedCondition;
import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleLanguageRegistry;
import com.example.youth_housing_finance.domain.loan.eligibility.JsonLoanEligibilityEvaluator;
import com.example.youth_housing_finance.domain.loan.eligibility.RegulatedAreaChecker;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.example.youth_housing_finance.domain.loan.model.LoanProductSource;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleDraftEntity;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleDraftJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleSetEntity;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleSetJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LoanProductEntity;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LoanProductJpaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 초안 생성·승인·발행의 상태 전이를 검증한다. Claude는 호출하지 않고
 * {@link EligibilityRuleExtractor}를 스텁으로 대체하며, 저장소는 인메모리 fake를 쓴다.
 */
class EligibilityRuleDraftAuthoringServiceTest {

    private static final String PRODUCT_ID = "NHUF_YOUTH_BEOTIMOK_JEONSE";
    private static final String SOURCE_URL = "https://nhuf.molit.go.kr/example";
    private static final String VALID_CAUTION = "추가 조건은 공식 안내와 취급은행에서 확인해야 합니다.";
    private static final String VALID_RULE = """
            {"type":"ALL_OF","children":[
              {"type":"ALL_OF","category":"APPLICANT","children":[
                {"type":"CONDITION","field":"AGE","operator":"BETWEEN","expectedValue":{"min":19,"max":34}}
              ]}
            ]}
            """;
    private static final String INVALID_RULE = """
            {"type":"ALL_OF","children":[
              {"type":"ALL_OF","category":"APPLICANT","children":[
                {"type":"CONDITION","field":"CREDIT_SCORE","operator":"GTE","expectedValue":700}
              ]}
            ]}
            """;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private StubExtractor extractor;
    private EligibilityRuleDraftAuthoringService service;

    /** 저장된 초안·규칙과 상품 마스터를 담는 인메모리 저장소. */
    private final Map<Long, EligibilityRuleDraftEntity> draftStore = new HashMap<>();
    private final List<EligibilityRuleSetEntity> ruleSetStore = new ArrayList<>();
    private final Map<String, LoanProductEntity> productStore = new HashMap<>();
    private final List<EligibilityRuleSetEntity> publishedRuleSets = new ArrayList<>();

    @BeforeEach
    void setUp() {
        RegulatedAreaChecker checker = (lawdCode, regulationType) -> false;
        EligibilityRuleLanguageRegistry registry = new EligibilityRuleLanguageRegistry(checker);
        registry.init();

        extractor = new StubExtractor();
        productStore.put(PRODUCT_ID, product(PRODUCT_ID));

        EligibilityRuleDraftJpaRepository draftRepository = mock(EligibilityRuleDraftJpaRepository.class);
        AtomicLong sequence = new AtomicLong();
        when(draftRepository.save(any())).thenAnswer(invocation -> {
            EligibilityRuleDraftEntity entity = invocation.getArgument(0);
            if (entity.getId() == null) {
                assignId(entity, sequence.incrementAndGet());
            }
            draftStore.put(entity.getId(), entity);
            return entity;
        });
        when(draftRepository.findById(any()))
                .thenAnswer(invocation -> Optional.ofNullable(draftStore.get(invocation.getArgument(0))));

        EligibilityRuleSetJpaRepository ruleSetRepository = mock(EligibilityRuleSetJpaRepository.class);
        when(ruleSetRepository.save(any())).thenAnswer(invocation -> {
            EligibilityRuleSetEntity entity = invocation.getArgument(0);
            ruleSetStore.add(entity);
            publishedRuleSets.add(entity);
            return entity;
        });
        when(ruleSetRepository.findFirstByProduct_IdOrderByVersionDesc(any()))
                .thenAnswer(invocation -> ruleSetStore.stream()
                        .filter(entity -> entity.getProduct().getId().equals(invocation.getArgument(0)))
                        .max(Comparator.comparing(EligibilityRuleSetEntity::getVersion)));

        LoanProductJpaRepository productRepository = mock(LoanProductJpaRepository.class);
        when(productRepository.findById(any()))
                .thenAnswer(invocation -> Optional.ofNullable(productStore.get(invocation.getArgument(0))));

        service = new EligibilityRuleDraftAuthoringService(
                extractor,
                registry,
                new EligibilityRuleDraftValidator(registry, new JsonLoanEligibilityEvaluator(checker)),
                draftRepository,
                ruleSetRepository,
                productRepository);
    }

    // --- generateDraft ---

    @Test
    void 검증을_통과한_초안은_VALIDATED로_저장된다() throws JsonProcessingException {
        extractor.result = extraction(VALID_RULE, VALID_CAUTION);

        EligibilityRuleDraft draft = service.generateDraft(PRODUCT_ID, SOURCE_URL);

        assertThat(draft.status()).isEqualTo(DraftStatus.VALIDATED);
        assertThat(draft.validationErrors()).isEmpty();
        assertThat(draft.sourceUrl()).isEqualTo(SOURCE_URL);
        assertThat(draft.supportedHousingTypes()).containsExactly(LoanHousingType.JEONSE);
    }

    @Test
    void 검증에_실패한_초안은_VALIDATION_FAILED와_오류목록을_함께_저장한다() throws JsonProcessingException {
        extractor.result = extraction(INVALID_RULE, VALID_CAUTION);

        EligibilityRuleDraft draft = service.generateDraft(PRODUCT_ID, SOURCE_URL);

        assertThat(draft.status()).isEqualTo(DraftStatus.VALIDATION_FAILED);
        assertThat(draft.validationErrors()).anyMatch(error -> error.contains("CREDIT_SCORE"));
    }

    @Test
    void 검증에_실패해도_초안_자체는_저장된다() throws JsonProcessingException {
        extractor.result = extraction(INVALID_RULE, VALID_CAUTION);

        service.generateDraft(PRODUCT_ID, SOURCE_URL);

        assertThat(draftStore).hasSize(1);
    }

    @Test
    void AI가_표현하지_못한_조건은_초안에_그대로_남는다() throws JsonProcessingException {
        extractor.result = new EligibilityRuleExtractionResult(
                "stub-model",
                objectMapper.readTree(VALID_RULE),
                Set.of(LoanHousingType.JEONSE),
                VALID_CAUTION,
                List.of(new UnsupportedCondition("신용점수 700점 이상", "규칙 언어에 신용점수 필드가 없음", "MANUAL")),
                objectMapper.readTree("[]"));

        EligibilityRuleDraft draft = service.generateDraft(PRODUCT_ID, SOURCE_URL);

        assertThat(draft.unsupportedConditions()).hasSize(1);
        assertThat(draft.unsupportedConditions().getFirst().sourceText()).isEqualTo("신용점수 700점 이상");
    }

    @Test
    void 등록되지_않은_상품이면_초안을_만들지_않는다() throws JsonProcessingException {
        extractor.result = extraction(VALID_RULE, VALID_CAUTION);

        assertThatThrownBy(() -> service.generateDraft("UNKNOWN_PRODUCT", SOURCE_URL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("UNKNOWN_PRODUCT");

        assertThat(draftStore).isEmpty();
    }

    // --- approveDraft ---

    @Test
    void VALIDATED_초안은_승인할_수_있다() throws JsonProcessingException {
        Long draftId = generateValidatedDraft();

        EligibilityRuleDraft approved = service.approveDraft(draftId, "kyj");

        assertThat(approved.status()).isEqualTo(DraftStatus.APPROVED);
        assertThat(approved.approvedBy()).isEqualTo("kyj");
        assertThat(approved.approvedAt()).isNotNull();
    }

    @Test
    void VALIDATION_FAILED_초안은_승인할_수_없다() throws JsonProcessingException {
        extractor.result = extraction(INVALID_RULE, VALID_CAUTION);
        Long draftId = service.generateDraft(PRODUCT_ID, SOURCE_URL).id();

        assertThatThrownBy(() -> service.approveDraft(draftId, "kyj"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("VALIDATED");
    }

    @Test
    void 이미_승인된_초안을_다시_승인할_수_없다() throws JsonProcessingException {
        Long draftId = generateValidatedDraft();
        service.approveDraft(draftId, "kyj");

        assertThatThrownBy(() -> service.approveDraft(draftId, "kyj"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void 승인자가_비어있으면_승인할_수_없다() throws JsonProcessingException {
        Long draftId = generateValidatedDraft();

        assertThatThrownBy(() -> service.approveDraft(draftId, "  "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("승인자");
    }

    @Test
    void 존재하지_않는_초안은_승인할_수_없다() {
        assertThatThrownBy(() -> service.approveDraft(999L, "kyj"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("999");
    }

    // --- publishDraft ---

    @Test
    void 기존_규칙이_없으면_버전_1로_발행한다() throws JsonProcessingException {
        Long draftId = generateValidatedDraft();
        service.approveDraft(draftId, "kyj");

        EligibilityRuleDraft published = service.publishDraft(draftId);

        assertThat(published.status()).isEqualTo(DraftStatus.PUBLISHED);
        assertThat(published.publishedVersion()).isEqualTo(1);
        assertThat(published.publishedRuleSetId()).isEqualTo(PRODUCT_ID + "-v1");
    }

    @Test
    void 기존_최고_버전이_3이면_4로_발행한다() throws JsonProcessingException {
        ruleSetStore.add(ruleSet(PRODUCT_ID + "-v3", 3));
        Long draftId = generateValidatedDraft();
        service.approveDraft(draftId, "kyj");

        EligibilityRuleDraft published = service.publishDraft(draftId);

        assertThat(published.publishedVersion()).isEqualTo(4);
        assertThat(published.publishedRuleSetId()).isEqualTo(PRODUCT_ID + "-v4");
    }

    @Test
    void 발행하면_실서비스_규칙_테이블에_초안_내용이_그대로_들어간다() throws JsonProcessingException {
        Long draftId = generateValidatedDraft();
        service.approveDraft(draftId, "kyj");

        service.publishDraft(draftId);

        assertThat(publishedRuleSets).hasSize(1);
        EligibilityRuleSetEntity saved = publishedRuleSets.getFirst();
        assertThat(saved.getProduct().getId()).isEqualTo(PRODUCT_ID);
        assertThat(saved.getCautionText()).isEqualTo(VALID_CAUTION);
        assertThat(saved.getSupportedHousingTypes()).containsExactly(LoanHousingType.JEONSE);
        assertThat(saved.getRuleDefinition()).isEqualTo(objectMapper.readTree(VALID_RULE));
    }

    @Test
    void 승인되지_않은_초안은_발행할_수_없다() throws JsonProcessingException {
        Long draftId = generateValidatedDraft();

        assertThatThrownBy(() -> service.publishDraft(draftId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APPROVED");

        assertThat(publishedRuleSets).isEmpty();
    }

    @Test
    void 이미_발행된_초안을_다시_발행할_수_없다() throws JsonProcessingException {
        Long draftId = generateValidatedDraft();
        service.approveDraft(draftId, "kyj");
        service.publishDraft(draftId);

        assertThatThrownBy(() -> service.publishDraft(draftId))
                .isInstanceOf(IllegalStateException.class);
    }

    // --- helpers ---

    private Long generateValidatedDraft() throws JsonProcessingException {
        extractor.result = extraction(VALID_RULE, VALID_CAUTION);
        return service.generateDraft(PRODUCT_ID, SOURCE_URL).id();
    }

    private EligibilityRuleExtractionResult extraction(String ruleJson, String cautionText)
            throws JsonProcessingException {
        return new EligibilityRuleExtractionResult(
                "stub-model",
                objectMapper.readTree(ruleJson),
                Set.of(LoanHousingType.JEONSE),
                cautionText,
                List.of(),
                objectMapper.readTree("[]"));
    }

    private static LoanProductEntity product(String id) {
        return LoanProductEntity.builder()
                .id(id)
                .name("테스트 상품")
                .source(LoanProductSource.HOUSING_FUND)
                .providerName("주택도시기금")
                .build();
    }

    private static EligibilityRuleSetEntity ruleSet(String id, int version) {
        return EligibilityRuleSetEntity.builder()
                .id(id)
                .product(product(PRODUCT_ID))
                .version(version)
                .build();
    }

    private static final class StubExtractor implements EligibilityRuleExtractor {
        private EligibilityRuleExtractionResult result;

        @Override
        public EligibilityRuleExtractionResult extract(
                String officialUrl, EligibilityRuleLanguageRegistry registry) {
            return result;
        }
    }

    /** 엔티티의 id에는 setter가 없으므로 DB가 채우는 식별자를 테스트에서 리플렉션으로 주입한다. */
    private static void assignId(EligibilityRuleDraftEntity entity, Long id) {
        try {
            var field = EligibilityRuleDraftEntity.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("테스트용 ID 주입 실패", e);
        }
    }
}
