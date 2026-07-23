package com.example.youth_housing_finance.infrastructure.external.financialproduct;

import com.example.youth_housing_finance.domain.model.SupportProgram;
import com.example.youth_housing_finance.domain.port.FetchResult;
import com.example.youth_housing_finance.domain.port.PolicyDataPort;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 금융감독원 파인/주택도시기금 사이트에서 수동으로 정리한 대출·정책 상품 정보를 읽는 어댑터.
 * 실시간 API가 없는 소스라 클래스패스 JSON 시드를 읽지만, ProgramSyncService 입장에서는
 * 다른 {@link PolicyDataPort} 구현체(예: 온통청년 어댑터)와 완전히 동일하게 취급된다.
 */
@Component
@RequiredArgsConstructor
public class FinancialProductSeedAdapter implements PolicyDataPort {

    private static final String SEED_PATH = "seed/financial-products.json";

    private final ObjectMapper objectMapper;

    @Override
    public FetchResult fetch() {
        try (InputStream in = new ClassPathResource(SEED_PATH).getInputStream()) {
            List<SupportProgram> programs = objectMapper.readValue(in, new TypeReference<List<SupportProgram>>() {
            });
            return FetchResult.of(programs);
        } catch (IOException e) {
            throw new IllegalStateException("금융상품 시드 데이터를 읽을 수 없습니다: " + SEED_PATH, e);
        }
    }

    @Override
    public String sourceName() {
        return "financial-product-seed";
    }
}
