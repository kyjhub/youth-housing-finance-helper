package com.example.youth_housing_finance.infrastructure.persistence;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.example.youth_housing_finance.domain.model.MarketPriceReference;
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
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * MOLIT 실거래가 API 일일 호출 한도 때문에 로컬 개발 중에는 실시간 동기화 대신,
 * 미리 받아둔 스냅샷으로 DB를 채운다. 프론트엔드가 대상주택을 아파트/아파트 이외로만
 * 구분해 입력받기 때문에, 시드 파일도 두 개로 나눠서 관리한다.
 * 이미 데이터가 있으면(예: MarketPriceSyncService가 먼저 성공적으로 채운 경우) 덮어쓰지 않는다.
 */
@Component
@Order(2)
@RequiredArgsConstructor
public class MarketPriceReferenceSeedInitializer implements ApplicationRunner {

    private static final List<String> SEED_PATHS = List.of(
            "seed/market-price-references-apartment.json",
            "seed/market-price-references-non-apartment.json"
    );

    @Qualifier("externalDataObjectMapper")
    private final ObjectMapper objectMapper;
    private final MarketPriceReferenceJpaRepository repository;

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
                throw new IllegalStateException("시세 Seed를 읽을 수 없습니다: " + seedPath, e);
            }
        }

        repository.saveAll(items.stream().map(this::toEntity).toList());
    }

    private MarketPriceReferenceEntity toEntity(SeedItem item) {
        return MarketPriceReferenceMapper.toEntity(new MarketPriceReference(
                item.region(),
                item.buildingType(),
                item.housingType(),
                YearMonth.parse(item.yearMonth()),
                item.medianDeposit(),
                item.medianMonthlyRent()
        ));
    }

    private record SeedItem(
            String region,
            BuildingType buildingType,
            HousingType housingType,
            String yearMonth,
            BigDecimal medianDeposit,
            BigDecimal medianMonthlyRent
    ) {
    }
}
