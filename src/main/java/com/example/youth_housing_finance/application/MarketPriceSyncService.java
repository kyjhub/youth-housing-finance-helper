package com.example.youth_housing_finance.application;

import com.example.youth_housing_finance.domain.model.MarketPriceReference;
import com.example.youth_housing_finance.domain.port.MarketPriceProvider;
import com.example.youth_housing_finance.infrastructure.persistence.MarketPriceReferenceJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.MarketPriceReferenceMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class MarketPriceSyncService {

    private final List<MarketPriceProvider> providers;
    private final MarketPriceReferenceJpaRepository repository;

    public MarketPriceSyncService(List<MarketPriceProvider> providers,
                                  MarketPriceReferenceJpaRepository repository) {
        this.providers = providers;
        this.repository = repository;
    }

    @Scheduled(cron = "${app.molit.apartment-rent.sync-cron:0 0 3 * * *}", zone = "Asia/Seoul")
    public void syncAll() {
        List<MarketPriceReference> snapshot = new ArrayList<>();

        for (MarketPriceProvider provider : providers) {
            try {
                List<MarketPriceReference> references = provider.fetchAll();
                snapshot.addAll(references);
                log.info("[{}] {}건 수집 완료", provider.sourceName(), references.size());
            } catch (Exception e) {
                log.error("[{}] 시세 수집 실패. 해당 provider를 건너뛰고 계속 진행합니다", provider.sourceName(), e);
                continue;
            }
        }

        repository.deleteAllInBatch();
        repository.saveAll(snapshot.stream().map(MarketPriceReferenceMapper::toEntity).toList());
        log.info("시세 스냅샷 {}건 교체 완료", snapshot.size());
    }
}
