package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.calculation.LoanCalculationType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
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
@Order(1)
@RequiredArgsConstructor
public class LoanProductCalculationPolicySeedInitializer
        implements ApplicationRunner {

    private static final String SEED_PATH =
            "seed/loan-product-calculation-policies.json";

    @Qualifier("externalDataObjectMapper")
    private final ObjectMapper objectMapper;
    private final LoanProductCalculationPolicyJpaRepository repository;
    private final LoanProductJpaRepository productRepository;
    private final EntityManager entityManager;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try (InputStream input =
                     new ClassPathResource(SEED_PATH).getInputStream()) {
            List<SeedItem> items = objectMapper.readValue(
                    input,
                    new TypeReference<List<SeedItem>>() {
                    });

            items.forEach(this::upsert);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "대출상품 계산 정책 Seed를 읽을 수 없습니다: "
                            + SEED_PATH,
                    e);
        }
    }

    private void upsert(SeedItem item) {
        repository.findById(item.productId())
                .ifPresentOrElse(
                        entity -> entity.update(
                                item.calculationType(),
                                item.parameters()),
                        () -> entityManager.persist(toEntity(item))
                );
    }

    private LoanProductCalculationPolicyEntity toEntity(SeedItem item) {
        LoanProductEntity product = productRepository
                .findById(item.productId())
                .orElseThrow(() -> new IllegalStateException(
                        "계산 정책에 해당하는 대출상품을 찾을 수 없습니다: "
                                + item.productId()));

        return LoanProductCalculationPolicyEntity.builder()
                .productId(item.productId())
                .product(product)
                .calculationType(item.calculationType())
                .parameters(item.parameters())
                .build();
    }

    private record SeedItem(
            String productId,
            LoanCalculationType calculationType,
            JsonNode parameters
    ) {
    }
}
