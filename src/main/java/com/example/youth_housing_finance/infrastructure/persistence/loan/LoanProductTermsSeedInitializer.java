package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanComponentType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
@Order(1)
@RequiredArgsConstructor
public class LoanProductTermsSeedInitializer implements ApplicationRunner {

    private static final String SEED_PATH = "seed/loan-product-terms.json";

    private final ObjectMapper objectMapper;
    private final LoanProductTermsJpaRepository repository;
    private final LoanProductJpaRepository productRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try (InputStream input =
                     new ClassPathResource(SEED_PATH).getInputStream()) {
            List<SeedItem> items = objectMapper.readValue(
                    input,
                    new TypeReference<List<SeedItem>>() {
                    });

            repository.saveAll(items.stream()
                    .map(this::toEntity)
                    .toList());
        } catch (IOException e) {
            throw new IllegalStateException(
                    "대출상품 상세정보 Seed를 읽을 수 없습니다: " + SEED_PATH,
                    e);
        }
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
                .cautionText(item.cautionText())
                .officialUrl(item.officialUrl())
                .verifiedDate(item.verifiedDate())
                .build();

        item.details().stream()
                .map(detail -> toDetail(item.productId(), detail))
                .forEach(terms::addDetail);

        return terms;
    }

    private LoanProductTermDetailEntity toDetail(
            String productId,
            DetailSeedItem item
    ) {
        return LoanProductTermDetailEntity.builder()
                .id(productId + ":" + item.componentType().name())
                .componentType(item.componentType())
                .minimumInterestRate(item.minimumInterestRate())
                .maximumInterestRate(item.maximumInterestRate())
                .advertisedMaximumLoanAmount(
                        item.advertisedMaximumLoanAmount())
                .interestRateSummary(item.interestRateSummary())
                .loanLimitSummary(item.loanLimitSummary())
                .build();
    }

    private record SeedItem(
            String productId,
            List<DetailSeedItem> details,
            String cautionText,
            String officialUrl,
            LocalDate verifiedDate
    ) {
    }

    private record DetailSeedItem(
            LoanComponentType componentType,
            BigDecimal minimumInterestRate,
            BigDecimal maximumInterestRate,
            Long advertisedMaximumLoanAmount,
            String interestRateSummary,
            String loanLimitSummary
    ) {
    }
}
