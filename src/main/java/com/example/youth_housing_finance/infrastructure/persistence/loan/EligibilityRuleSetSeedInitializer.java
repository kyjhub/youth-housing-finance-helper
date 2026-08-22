package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleSetValidator;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;

@Component
@Order(1)
@RequiredArgsConstructor
public class EligibilityRuleSetSeedInitializer implements ApplicationRunner {

    private static final String SEED_PATH = "seed/loan-eligibility-rule-sets.json";

    @Qualifier("externalDataObjectMapper")
    private final ObjectMapper objectMapper;
    private final EligibilityRuleSetJpaRepository repository;
    private final LoanProductJpaRepository productRepository;
    private final EligibilityRuleSetValidator validator;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try (InputStream in = new ClassPathResource(SEED_PATH).getInputStream()) {
            List<SeedItem> items =
                    objectMapper.readValue(in, new TypeReference<List<SeedItem>>() {
                    });

            validateAll(items);

            repository.saveAll(items.stream()
                    .map(this::toEntity)
                    .toList());
        } catch (IOException e) {
            throw new IllegalStateException(
                    "대출 자격요건 Seed를 읽을 수 없습니다: " + SEED_PATH,
                    e);
        }
    }

    /**
     * 규칙 오타는 요청 시점에 발견되면 추천 API 전체를 실패시키거나(모르는 필드/연산자)
     * 조건을 조용히 무시하게 만든다(범위 혼선). 기동 시점에 전부 모아서 실패시킨다.
     */
    private void validateAll(List<SeedItem> items) {
        List<String> failures = items.stream()
                .flatMap(item -> validator.validate(item.ruleDefinition()).stream()
                        .map(error -> item.id() + ": " + error))
                .toList();

        if (!failures.isEmpty()) {
            throw new IllegalStateException(
                    "대출 자격요건 Seed 규칙이 규칙 언어에 맞지 않습니다 (" + failures.size() + "건)\n  - "
                            + String.join("\n  - ", failures));
        }
    }

    private EligibilityRuleSetEntity toEntity(SeedItem item) {
        LoanProductEntity product = productRepository
                .findById(item.productId())
                .orElseThrow(() -> new IllegalStateException(
                        "규칙에 해당하는 주택도시기금 상품을 찾을 수 없습니다: "
                                + item.productId()));

        return EligibilityRuleSetEntity.builder()
                .id(item.id())
                .product(product)
                .version(item.version())
                .supportedHousingTypes(item.supportedHousingTypes())
                .ruleDefinition(item.ruleDefinition())
                .cautionText(item.cautionText())
                .build();
    }

    private record SeedItem(
            String id,
            String productId,
            Integer version,
            Set<LoanHousingType> supportedHousingTypes,
            JsonNode ruleDefinition,
            String cautionText
    ) {
    }
}
