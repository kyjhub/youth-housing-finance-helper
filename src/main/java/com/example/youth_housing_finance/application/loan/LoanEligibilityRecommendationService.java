package com.example.youth_housing_finance.application.loan;

import com.example.youth_housing_finance.domain.loan.calculation.LoanCalculationContext;
import com.example.youth_housing_finance.domain.loan.calculation.LoanEstimateCalculatorDispatcher;
import com.example.youth_housing_finance.domain.loan.calculation.LoanInterestEstimate;
import com.example.youth_housing_finance.domain.loan.calculation.LoanProductCalculationPolicy;
import com.example.youth_housing_finance.domain.loan.eligibility.EvaluationScope;
import com.example.youth_housing_finance.domain.loan.eligibility.EvaluationStatus;
import com.example.youth_housing_finance.domain.loan.eligibility.JsonLoanEligibilityEvaluator;
import com.example.youth_housing_finance.domain.loan.eligibility.LoanEligibilityDecision;
import com.example.youth_housing_finance.domain.loan.eligibility.RuleEvaluationResult;
import com.example.youth_housing_finance.domain.loan.model.EligibilityRuleSet;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.LoanProduct;
import com.example.youth_housing_finance.domain.loan.model.LoanProductDetails;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTerms;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleSetEntity;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleSetJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleSetMapper;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LoanProductJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LoanProductCalculationPolicyJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LoanProductCalculationPolicyMapper;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LoanProductMapper;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LoanProductTermsJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LoanProductTermsMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanEligibilityRecommendationService {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final JsonLoanEligibilityEvaluator evaluator;
    private final EligibilityRuleSetJpaRepository ruleSetRepository;
    private final LoanProductJpaRepository productRepository;
    private final LoanProductTermsJpaRepository termsRepository;
    private final LoanProductCalculationPolicyJpaRepository calculationPolicyRepository;
    private final LoanEstimateCalculatorDispatcher estimateCalculatorDispatcher;

    @Transactional(readOnly = true)
    public RecommendationResult recommend(LoanApplicantProfile applicant) {
        return recommendInternal(applicant, null, EvaluationScope.APPLICANT_ONLY);
    }

    @Transactional(readOnly = true)
    public RecommendationResult recommend(
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario
    ) {
        return recommendInternal(applicant, scenario, EvaluationScope.FULL);
    }

    private RecommendationResult recommendInternal(
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario,
            EvaluationScope scope
    ) {
        LocalDate applicationDate = LocalDate.now(KOREA_ZONE);
        Map<String, LoanProduct> products = productRepository.findAll().stream()
                .map(LoanProductMapper::toDomain)
                .collect(Collectors.toMap(
                        LoanProduct::id,
                        Function.identity()));
        Map<String, LoanProductTerms> terms = termsRepository.findAll().stream()
                .map(LoanProductTermsMapper::toDomain)
                .collect(Collectors.toMap(
                        LoanProductTerms::productId,
                        Function.identity()));
        Map<String, LoanProductCalculationPolicy> calculationPolicies =
                calculationPolicyRepository.findAll().stream()
                        .map(LoanProductCalculationPolicyMapper::toDomain)
                        .collect(Collectors.toMap(
                                LoanProductCalculationPolicy::productId,
                                Function.identity()));

        List<RecommendationItem> recommendations = latestRuleSets().stream()
                .filter(rule -> scope == EvaluationScope.APPLICANT_ONLY
                        || rule.supportedHousingTypes().contains(scenario.housingType()))
                .map(rule -> evaluate(
                        applicant,
                        scenario,
                        rule,
                        applicationDate,
                        scope))
                .filter(decision -> decision.status() != EvaluationStatus.FAIL)
                .map(decision -> toItem(
                        decision,
                        products.get(decision.productId()),
                        terms.get(decision.productId()),
                        scope == EvaluationScope.FULL
                                ? calculateEstimate(
                                        applicant,
                                        scenario,
                                        calculationPolicies.get(decision.productId()),
                                        applicationDate)
                                : null))
                .sorted(Comparator
                        .comparing((RecommendationItem item) -> item.status() != EvaluationStatus.PASS)
                        .thenComparing(RecommendationItem::productName))
                .toList();

        return new RecommendationResult(
                scope,
                applicationDate,
                recommendations.size(),
                recommendations);
    }

    private List<EligibilityRuleSet> latestRuleSets() {
        Map<String, EligibilityRuleSetEntity> latestByProduct = new LinkedHashMap<>();
        for (EligibilityRuleSetEntity entity : ruleSetRepository.findAll()) {
            latestByProduct.merge(
                    entity.getProduct().getId(),
                    entity,
                    (left, right) -> left.getVersion() >= right.getVersion()
                            ? left
                            : right);
        }
        return latestByProduct.values().stream()
                .map(EligibilityRuleSetMapper::toDomain)
                .toList();
    }

    private LoanEligibilityDecision evaluate(
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario,
            EligibilityRuleSet rule,
            LocalDate applicationDate,
            EvaluationScope scope
    ) {
        return scope == EvaluationScope.APPLICANT_ONLY
                ? evaluator.evaluate(applicant, rule, applicationDate)
                : evaluator.evaluate(applicant, scenario, rule, applicationDate);
    }

    private RecommendationItem toItem(
            LoanEligibilityDecision decision,
            LoanProduct product,
            LoanProductTerms terms,
            ProductCalculationResult calculation
    ) {
        if (product == null) {
            throw new IllegalStateException(
                    "자격 규칙에 해당하는 대출상품이 없습니다: " + decision.productId());
        }

        LoanProductDetails details = terms == null ? null : terms.details();
        return new RecommendationItem(
                product.id(),
                product.name(),
                product.source().name(),
                product.providerName(),
                product.handlingInstitutionNames(),
                decision.status(),
                decision.categoryResults(),
                unresolvedFields(decision.rootResult()),
                decision.cautionText(),
                details,
                terms == null ? null : terms.cautionText(),
                terms == null ? null : terms.officialUrl(),
                calculation);
    }

    private ProductCalculationResult calculateEstimate(
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario,
            LoanProductCalculationPolicy policy,
            LocalDate applicationDate
    ) {
        if (policy == null) {
            return ProductCalculationResult.unavailable(
                    "이 상품의 예상 한도·이자 계산 정책이 아직 준비되지 않았습니다.");
        }
        try {
            LoanInterestEstimate estimate = estimateCalculatorDispatcher.calculate(
                    new LoanCalculationContext(
                            applicant,
                            scenario,
                            policy,
                            applicationDate));
            return ProductCalculationResult.available(estimate);
        } catch (RuntimeException exception) {
            log.warn("대출상품 예상 한도·이자 계산 실패. productId={}, reason={}",
                    policy.productId(), exception.getMessage());
            String reason = exception.getMessage();
            return ProductCalculationResult.unavailable(
                    reason == null || reason.isBlank()
                            ? "입력한 정보로 예상 한도·이자를 계산할 수 없습니다."
                            : reason);
        }
    }

    private List<String> unresolvedFields(RuleEvaluationResult root) {
        Set<String> fields = new LinkedHashSet<>();
        collectUnresolvedFields(root, fields);
        return List.copyOf(fields);
    }

    private void collectUnresolvedFields(
            RuleEvaluationResult result,
            Set<String> fields
    ) {
        if (result == null || result.status() != EvaluationStatus.UNKNOWN) {
            return;
        }
        if ("CONDITION".equals(result.nodeType()) && result.field() != null) {
            fields.add(result.field());
        }
        result.children().forEach(child -> collectUnresolvedFields(child, fields));
    }

    public record RecommendationResult(
            EvaluationScope scope,
            LocalDate applicationDate,
            int count,
            List<RecommendationItem> recommendations
    ) {
        public RecommendationResult {
            recommendations = recommendations == null
                    ? List.of()
                    : List.copyOf(recommendations);
        }
    }

    public record RecommendationItem(
            String productId,
            String productName,
            String source,
            String providerName,
            List<String> handlingInstitutionNames,
            EvaluationStatus status,
            Map<String, EvaluationStatus> categoryResults,
            List<String> unresolvedFields,
            String eligibilityCautionText,
            LoanProductDetails details,
            String productCautionText,
            String officialUrl,
            ProductCalculationResult calculation
    ) {
    }

    public record ProductCalculationResult(
            boolean available,
            LoanInterestEstimate estimate,
            String unavailableReason
    ) {
        public static ProductCalculationResult available(
                LoanInterestEstimate estimate
        ) {
            return new ProductCalculationResult(true, estimate, null);
        }

        public static ProductCalculationResult unavailable(String reason) {
            return new ProductCalculationResult(false, null, reason);
        }
    }
}
