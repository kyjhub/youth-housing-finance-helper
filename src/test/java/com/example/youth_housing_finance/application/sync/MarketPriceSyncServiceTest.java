package com.example.youth_housing_finance.application.sync;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.example.youth_housing_finance.domain.model.MolitTransactionSnapshot;
import com.example.youth_housing_finance.domain.port.MarketPriceProvider;
import com.example.youth_housing_finance.infrastructure.persistence.molit.MolitTransactionJpaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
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
        MolitTransactionJpaRepository repository = mock(MolitTransactionJpaRepository.class);
        MolitTransactionSnapshot snapshot = new MolitTransactionSnapshot(
                BuildingType.APARTMENT, "11680", "서울특별시", HousingType.JEONSE, "2026-07",
                new BigDecimal("300000000"), BigDecimal.ZERO, new BigDecimal("59.34"),
                new ObjectMapper().createObjectNode());

        when(failedProvider.sourceName()).thenReturn("failed");
        when(failedProvider.fetchAll()).thenThrow(new RuntimeException("외부 API 실패"));
        when(successfulProvider.sourceName()).thenReturn("successful");
        when(successfulProvider.fetchAll()).thenReturn(List.of(snapshot));

        new MarketPriceSyncService(List.of(failedProvider, successfulProvider), repository).syncAll();

        verify(successfulProvider).fetchAll();
        verify(repository).deleteAllInBatch();
        verify(repository).saveAll(anyList());
    }
}
