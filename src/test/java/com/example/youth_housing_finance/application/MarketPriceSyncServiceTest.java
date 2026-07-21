package com.example.youth_housing_finance.application;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.example.youth_housing_finance.domain.model.MarketPriceReference;
import com.example.youth_housing_finance.domain.port.MarketPriceProvider;
import com.example.youth_housing_finance.infrastructure.persistence.MarketPriceReferenceJpaRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MarketPriceSyncServiceTest {

    @Test
    void 한_provider가_실패해도_다음_provider의_데이터를_저장() {
        MarketPriceProvider failedProvider = mock(MarketPriceProvider.class);
        MarketPriceProvider successfulProvider = mock(MarketPriceProvider.class);
        MarketPriceReferenceJpaRepository repository = mock(MarketPriceReferenceJpaRepository.class);
        MarketPriceReference reference = new MarketPriceReference(
                "서울", BuildingType.APARTMENT, HousingType.JEONSE, YearMonth.of(2026, 7),
                new BigDecimal("300000000"), BigDecimal.ZERO);

        when(failedProvider.sourceName()).thenReturn("failed");
        when(failedProvider.fetchAll()).thenThrow(new RuntimeException("외부 API 실패"));
        when(successfulProvider.sourceName()).thenReturn("successful");
        when(successfulProvider.fetchAll()).thenReturn(List.of(reference));

        new MarketPriceSyncService(List.of(failedProvider, successfulProvider), repository).syncAll();

        verify(successfulProvider).fetchAll();
        verify(repository).deleteAllInBatch();
        verify(repository).saveAll(anyList());
    }
}
