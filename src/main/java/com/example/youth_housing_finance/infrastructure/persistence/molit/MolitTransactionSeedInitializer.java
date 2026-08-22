package com.example.youth_housing_finance.infrastructure.persistence.molit;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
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
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * MOLIT 실거래가 API 일일 호출 한도 때문에, 로컬 개발 중에는 미리 받아둔 개별 거래
 * 스냅샷(seed/molit-transactions-*.json)으로 DB를 채운다. 중앙값이 아니라 원본 거래를
 * 그대로 저장하므로, 사용자 대상주택 조건과 가장 가까운 실거래 1건을 조회하는 데 쓴다.
 */
@Component
@Order(2)
@RequiredArgsConstructor
public class MolitTransactionSeedInitializer implements ApplicationRunner {

    private static final List<String> SEED_PATHS = List.of(
            "seed/molit-transactions-apartment.json",
            "seed/molit-transactions-non-apartment.json"
    );

    @Qualifier("externalDataObjectMapper")
    private final ObjectMapper objectMapper;
    private final MolitTransactionJpaRepository repository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }

        List<SeedItem> items = new ArrayList<>();
        for (String seedPath : SEED_PATHS) {
            try (InputStream input = new ClassPathResource(seedPath).getInputStream()) {
                items.addAll(objectMapper.readValue(input, new TypeReference<List<SeedItem>>() {
                }));
            } catch (IOException e) {
                throw new IllegalStateException("MOLIT 실거래 Seed를 읽을 수 없습니다: " + seedPath, e);
            }
        }

        repository.saveAll(items.stream().map(this::toEntity).toList());
    }

    private MolitTransactionEntity toEntity(SeedItem item) {
        return new MolitTransactionEntity(
                null,
                item.buildingType(),
                item.lawdCd(),
                item.region(),
                item.housingType(),
                item.dealYearMonth(),
                item.deposit(),
                item.monthlyRent(),
                item.exclusiveArea(),
                item.rawItem());
    }

    private record SeedItem(
            BuildingType buildingType,
            String lawdCd,
            String region,
            HousingType housingType,
            String dealYearMonth,
            BigDecimal deposit,
            BigDecimal monthlyRent,
            BigDecimal exclusiveArea,
            JsonNode rawItem
    ) {
    }
}
