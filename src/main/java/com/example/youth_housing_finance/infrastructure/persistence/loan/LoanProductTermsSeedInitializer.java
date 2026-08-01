package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.fasterxml.jackson.core.type.TypeReference;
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
public class LoanProductTermsSeedInitializer implements ApplicationRunner {

    private static final String SEED_PATH = "seed/loan-product-terms.json";

    @Qualifier("externalDataObjectMapper")
    private final ObjectMapper objectMapper;
    private final LoanProductTermsJpaRepository repository;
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
                    "대출상품 상세정보 Seed를 읽을 수 없습니다: " + SEED_PATH,
                    e);
        }
    }

    private void upsert(SeedItem item) {
        repository.findById(item.productId())
                .ifPresentOrElse(
                        entity -> entity.update(
                                item.details().productName(),
                                item.details().loanTarget(),
                                item.details().interestRate(),
                                item.details().loanLimit(),
                                item.details().loanPeriod(),
                                item.cautionText(),
                                item.officialUrl()),
                        () -> entityManager.persist(toEntity(item))
                );
    }

    private LoanProductTermsEntity toEntity(SeedItem item) {
        LoanProductEntity product = productRepository
                .findById(item.productId())
                .orElseThrow(() -> new IllegalStateException(
                        "상세정보에 해당하는 대출상품을 찾을 수 없습니다: "
                                + item.productId()));

        LoanProductTermsEntity terms = LoanProductTermsEntity.builder()
                .productId(item.productId())
                .product(product)
                .productName(item.details().productName())
                .loanTarget(item.details().loanTarget())
                .interestRate(item.details().interestRate())
                .loanLimit(item.details().loanLimit())
                .loanPeriod(item.details().loanPeriod())
                .cautionText(item.cautionText())
                .officialUrl(item.officialUrl())
                .build();

        return terms;
    }

    private record SeedItem(
            String productId,
            DetailsSeedItem details,
            String cautionText,
            String officialUrl
    ) {
    }

    private record DetailsSeedItem(
            String productName,
            String loanTarget,
            String interestRate,
            String loanLimit,
            String loanPeriod
    ) {
    }
}
