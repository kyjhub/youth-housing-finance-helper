package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanProductSource;
import com.fasterxml.jackson.core.type.TypeReference;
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

@Component
@Order(0)
@RequiredArgsConstructor
public class LoanProductSeedInitializer
        implements ApplicationRunner {

    private static final String SEED_PATH =
            "seed/loan-products.json";

    @Qualifier("externalDataObjectMapper")
    private final ObjectMapper objectMapper;
    private final LoanProductJpaRepository repository;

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
                    "주택도시기금 대출상품 Seed를 읽을 수 없습니다: " + SEED_PATH,
                    e);
        }
    }

    private LoanProductEntity toEntity(SeedItem item) {
        return LoanProductEntity.builder()
                .id(item.id())
                .name(item.name())
                .source(item.source())
                .providerName(item.providerName())
                .handlingInstitutionNames(item.handlingInstitutionNames())
                .build();
    }

    private record SeedItem(
            String id,
            String name,
            LoanProductSource source,
            String providerName,
            List<String> handlingInstitutionNames
    ) {
    }
}
