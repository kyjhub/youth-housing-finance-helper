package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanComponentType;
import com.example.youth_housing_finance.domain.loan.model.LoanProductSource;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTerms;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LoanProductTermsMapperTest {

    @Test
    void mapsComponentTermsToDomain() {
        LoanProductEntity product = LoanProductEntity.builder()
                .id("TEST_PRODUCT")
                .name("테스트 상품")
                .source(LoanProductSource.HOUSING_FUND)
                .providerName("테스트 기관")
                .handlingInstitutionNames(List.of("테스트 은행"))
                .build();
        LoanProductTermsEntity terms = LoanProductTermsEntity.builder()
                .product(product)
                .cautionText("주의사항")
                .officialUrl("https://example.com")
                .verifiedDate(LocalDate.of(2026, 7, 30))
                .build();
        terms.addDetail(LoanProductTermDetailEntity.builder()
                .id("TEST_PRODUCT:DEPOSIT")
                .componentType(LoanComponentType.DEPOSIT)
                .minimumInterestRate(new BigDecimal("1.3000"))
                .maximumInterestRate(new BigDecimal("1.3000"))
                .advertisedMaximumLoanAmount(45_000_000L)
                .interestRateSummary("보증금 금리")
                .loanLimitSummary("보증금 한도")
                .build());

        LoanProductTerms result = LoanProductTermsMapper.toDomain(terms);

        assertThat(result.productId()).isEqualTo("TEST_PRODUCT");
        assertThat(result.details()).singleElement().satisfies(detail -> {
            assertThat(detail.componentType())
                    .isEqualTo(LoanComponentType.DEPOSIT);
            assertThat(detail.minimumInterestRate())
                    .isEqualByComparingTo("1.3000");
            assertThat(detail.maximumInterestRate())
                    .isEqualByComparingTo("1.3000");
            assertThat(detail.advertisedMaximumLoanAmount())
                    .isEqualTo(45_000_000L);
        });
        assertThat(result.cautionText()).isEqualTo("주의사항");
        assertThat(result.officialUrl()).isEqualTo("https://example.com");
        assertThat(result.verifiedDate())
                .isEqualTo(LocalDate.of(2026, 7, 30));
    }
}
