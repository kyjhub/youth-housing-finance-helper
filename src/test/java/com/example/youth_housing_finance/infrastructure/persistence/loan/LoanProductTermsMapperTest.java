package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.LoanProductSource;
import com.example.youth_housing_finance.domain.loan.model.LoanProductTerms;
import org.junit.jupiter.api.Test;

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
                .productName("테스트 상품")
                .loanTarget("테스트 대상")
                .interestRate("테스트 금리")
                .loanLimit("테스트 한도")
                .loanPeriod("테스트 기간")
                .cautionText("주의사항")
                .officialUrl("https://example.com")
                .build();
        LoanProductTerms result = LoanProductTermsMapper.toDomain(terms);

        assertThat(result.productId()).isEqualTo("TEST_PRODUCT");
        assertThat(result.details().productName()).isEqualTo("테스트 상품");
        assertThat(result.details().loanTarget()).isEqualTo("테스트 대상");
        assertThat(result.details().interestRate()).isEqualTo("테스트 금리");
        assertThat(result.details().loanLimit()).isEqualTo("테스트 한도");
        assertThat(result.details().loanPeriod()).isEqualTo("테스트 기간");
        assertThat(result.cautionText()).isEqualTo("주의사항");
        assertThat(result.officialUrl()).isEqualTo("https://example.com");
    }
}
