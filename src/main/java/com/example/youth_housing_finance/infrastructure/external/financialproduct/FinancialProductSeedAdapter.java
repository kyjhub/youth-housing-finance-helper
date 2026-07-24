package com.example.youth_housing_finance.infrastructure.external.financialproduct;

import com.example.youth_housing_finance.domain.port.ExternalDataSyncPort;
import com.example.youth_housing_finance.domain.port.SyncResult;
import com.example.youth_housing_finance.domain.rule.AgeRangeRule;
import com.example.youth_housing_finance.domain.rule.AssetCeilingRule;
import com.example.youth_housing_finance.domain.rule.EligibilityRule;
import com.example.youth_housing_finance.domain.rule.IncomeCeilingRule;
import com.example.youth_housing_finance.domain.rule.RegionRule;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 금융감독원 파인/주택도시기금 사이트에서 수동으로 정리한 대출·정책 상품 정보를 읽어
 * Seed 전용 테이블에 동기화하는 어댑터.
 */
@Component
@RequiredArgsConstructor
public class FinancialProductSeedAdapter implements ExternalDataSyncPort {

    public static final String SOURCE_NAME = "financial-product-seed";

    private static final String SEED_PATH = "seed/financial-products.json";

    private final ObjectMapper objectMapper;
    private final SeedFinancialProductJpaRepository repository;

    @Override
    public SyncResult sync() {
        try (InputStream in = new ClassPathResource(SEED_PATH).getInputStream()) {
            List<SeedFinancialProductItem> items =
                    objectMapper.readValue(in, new TypeReference<List<SeedFinancialProductItem>>() {
            });
            repository.deleteAllInBatch();
            repository.saveAll(items.stream().map(this::toEntity).toList());
            return new SyncResult(items.size(), createEligibilityRules());
        } catch (IOException e) {
            throw new IllegalStateException("금융상품 시드 데이터를 읽을 수 없습니다: " + SEED_PATH, e);
        }
    }

    @Override
    public String sourceName() {
        return SOURCE_NAME;
    }

    /**
     * 아래 수치(나이/소득/자산/지역 조건)는 사용자가 확인해준 값이 아니라 Claude가 만든
     * 미검증 placeholder다. 실제 온통청년/주택도시기금 공시 자격요건으로 교체하기 전까지는
     * 이 서비스가 산출하는 매칭 결과를 신뢰하면 안 된다.
     */
    private Map<String, EligibilityRule> createEligibilityRules() {
        return Map.of(
                "BEOTIMOK",
                new AgeRangeRule(19, 34)
                        .and(new IncomeCeilingRule(new BigDecimal("50000000")))
                        .and(new AssetCeilingRule(new BigDecimal("325000000"))),
                "YOUTH_MONTHLY_RENT",
                new AgeRangeRule(19, 34)
                        .and(new IncomeCeilingRule(new BigDecimal("26000000")))
                        .and(new RegionRule("서울", "경기", "인천"))
        );
    }

    private SeedFinancialProductEntity toEntity(SeedFinancialProductItem item) {
        return new SeedFinancialProductEntity(
                item.programId(),
                item.name(),
                item.description(),
                item.eligibilitySummary(),
                item.applicationPeriod(),
                item.requiredDocuments(),
                item.sourceName()
        );
    }

    private record SeedFinancialProductItem(
            String programId,
            String name,
            String category,
            String description,
            String eligibilitySummary,
            String applicationPeriod,
            String requiredDocuments,
            String sourceName
    ) {
    }
}
