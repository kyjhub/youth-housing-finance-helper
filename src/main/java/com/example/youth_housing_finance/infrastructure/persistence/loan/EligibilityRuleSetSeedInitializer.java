package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Component
@RequiredArgsConstructor
public class EligibilityRuleSetSeedInitializer implements ApplicationRunner {

    private static final String SEED_PATH = "seed/loan-eligibility-rule-sets.json";

    private final ObjectMapper objectMapper;
    private final EligibilityRuleSetJpaRepository repository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try (InputStream in = new ClassPathResource(SEED_PATH).getInputStream()) {
            List<SeedItem> items =
                    objectMapper.readValue(in, new TypeReference<List<SeedItem>>() {
                    });

            repository.saveAll(items.stream()
                    .map(this::toEntity)
                    .toList());
        } catch (IOException e) {
            throw new IllegalStateException(
                    "대출 자격요건 Seed를 읽을 수 없습니다: " + SEED_PATH,
                    e);
        }
    }

    private EligibilityRuleSetEntity toEntity(SeedItem item) {
        return EligibilityRuleSetEntity.builder()
                .id(item.id())
                .productId(item.productId())
                .version(item.version())
                .ruleDefinition(item.ruleDefinition())
                .cautionText(item.cautionText())
                .build();
    }

    private record SeedItem(
            String id,
            String productId,
            Integer version,
            JsonNode ruleDefinition,
            String cautionText
    ) {
    }
}
