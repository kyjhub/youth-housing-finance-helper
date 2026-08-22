package com.example.youth_housing_finance.application.loan.authoring;

import com.example.youth_housing_finance.domain.loan.authoring.DraftStatus;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleDraft;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleDraftValidator;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleExtractionResult;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleExtractor;
import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleLanguageRegistry;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleDraftEntity;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleDraftJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleDraftMapper;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleSetEntity;
import com.example.youth_housing_finance.infrastructure.persistence.loan.EligibilityRuleSetJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LoanProductEntity;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LoanProductJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EligibilityRuleDraftAuthoringService {

    private final EligibilityRuleExtractor extractor;
    private final EligibilityRuleLanguageRegistry registry;
    private final EligibilityRuleDraftValidator validator;
    private final EligibilityRuleDraftJpaRepository draftRepository;
    private final EligibilityRuleSetJpaRepository ruleSetRepository;
    private final LoanProductJpaRepository productRepository;

    @Transactional
    public EligibilityRuleDraft generateDraft(String productId, String sourceUrl) {
        LoanProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalStateException(
                        "자격요건 규칙 초안을 생성할 대출상품을 찾을 수 없습니다: " + productId));

        EligibilityRuleExtractionResult extraction = extractor.extract(sourceUrl, registry);
        Instant now = Instant.now();

        EligibilityRuleDraftEntity draft = EligibilityRuleDraftEntity.builder()
                .product(product)
                .sourceUrl(sourceUrl)
                .aiModel(extraction.aiModel())
                .aiRawResponse(extraction.rawResponse())
                .ruleDefinition(extraction.ruleDefinition())
                .supportedHousingTypes(extraction.supportedHousingTypes())
                .cautionText(extraction.cautionText())
                .unsupportedConditions(EligibilityRuleDraftMapper.unsupportedConditionsToJson(extraction.unsupportedConditions()))
                .status(DraftStatus.GENERATED)
                .createdAt(now)
                .updatedAt(now)
                .build();

        List<String> errors = validator.validate(extraction.ruleDefinition(), extraction.cautionText());
        if (errors.isEmpty()) {
            draft.markValidated(now);
        } else {
            draft.markValidationFailed(errors, now);
        }

        EligibilityRuleDraftEntity saved = draftRepository.save(draft);
        return EligibilityRuleDraftMapper.toDomain(saved);
    }

    @Transactional
    public EligibilityRuleDraft approveDraft(Long draftId, String approvedBy) {
        if (approvedBy == null || approvedBy.isBlank()) {
            throw new IllegalArgumentException("승인자는 필수입니다");
        }

        EligibilityRuleDraftEntity draft = draftRepository.findById(draftId)
                .orElseThrow(() -> new IllegalStateException("자격요건 규칙 초안을 찾을 수 없습니다: " + draftId));

        if (draft.getStatus() != DraftStatus.VALIDATED) {
            throw new IllegalStateException(
                    "VALIDATED 상태의 초안만 승인할 수 있습니다. 현재 상태: " + draft.getStatus());
        }

        draft.markApproved(approvedBy, Instant.now());
        return EligibilityRuleDraftMapper.toDomain(draftRepository.save(draft));
    }

    @Transactional
    public EligibilityRuleDraft publishDraft(Long draftId) {
        EligibilityRuleDraftEntity draft = draftRepository.findById(draftId)
                .orElseThrow(() -> new IllegalStateException("자격요건 규칙 초안을 찾을 수 없습니다: " + draftId));

        if (draft.getStatus() != DraftStatus.APPROVED) {
            throw new IllegalStateException(
                    "APPROVED 상태의 초안만 발행할 수 있습니다. 현재 상태: " + draft.getStatus());
        }

        LoanProductEntity product = draft.getProduct();
        int nextVersion = ruleSetRepository.findFirstByProduct_IdOrderByVersionDesc(product.getId())
                .map(entity -> entity.getVersion() + 1)
                .orElse(1);

        EligibilityRuleSetEntity ruleSet = EligibilityRuleSetEntity.builder()
                .id(product.getId() + "-v" + nextVersion)
                .product(product)
                .version(nextVersion)
                .supportedHousingTypes(draft.getSupportedHousingTypes())
                .ruleDefinition(draft.getRuleDefinition())
                .cautionText(draft.getCautionText())
                .build();
        EligibilityRuleSetEntity savedRuleSet = ruleSetRepository.save(ruleSet);

        draft.markPublished(savedRuleSet.getId(), nextVersion, Instant.now());
        return EligibilityRuleDraftMapper.toDomain(draftRepository.save(draft));
    }
}
