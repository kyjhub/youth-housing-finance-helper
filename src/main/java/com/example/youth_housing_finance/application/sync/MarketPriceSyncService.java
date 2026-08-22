package com.example.youth_housing_finance.application.sync;

import com.example.youth_housing_finance.domain.model.MolitTransactionSnapshot;
import com.example.youth_housing_finance.domain.port.MarketPriceProvider;
import com.example.youth_housing_finance.infrastructure.persistence.molit.MolitTransactionJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.molit.MolitTransactionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class MarketPriceSyncService {

    private final List<MarketPriceProvider> providers;
    private final MolitTransactionJpaRepository repository;

    @Scheduled(cron = "${app.molit.apartment-rent.sync-cron:0 0 3 * * *}", zone = "Asia/Seoul")
    public void syncAll() {
        List<MolitTransactionSnapshot> snapshot = new ArrayList<>();

        for (MarketPriceProvider provider : providers) {
            try {
                List<MolitTransactionSnapshot> snapshots = provider.fetchAll();
                snapshot.addAll(snapshots);
                log.info("[{}] {}건 수집 완료", provider.sourceName(), snapshots.size());
            } catch (Exception e) {
                log.error("[{}] 시세 수집 실패. 해당 provider를 건너뛰고 계속 진행합니다", provider.sourceName(), e);
                continue;
            }
        }

        repository.deleteAllInBatch();
        repository.saveAll(snapshot.stream().map(MolitTransactionMapper::toEntity).toList());
        log.info("실거래 스냅샷 {}건 교체 완료", snapshot.size());
    }
}
