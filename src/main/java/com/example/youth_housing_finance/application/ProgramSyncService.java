package com.example.youth_housing_finance.application;

import com.example.youth_housing_finance.domain.port.FetchResult;
import com.example.youth_housing_finance.domain.port.PolicyDataPort;
import com.example.youth_housing_finance.domain.rule.PolicyEligibilityRegistry;
import com.example.youth_housing_finance.infrastructure.persistence.SupportProgramJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.SupportProgramMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 등록된 모든 {@link PolicyDataPort} 구현체를 배치로 호출해 DB에 적재한다.
 * 소스 하나가 실패해도 다른 소스 적재는 계속되도록 소스별로 예외를 격리한다.
 * 새 데이터소스는 PolicyDataPort 구현체를 빈으로 등록하기만 하면 이 서비스가 자동으로 인식한다(OCP).
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ProgramSyncService implements ApplicationRunner {

    private final List<PolicyDataPort> policyDataPorts;
    private final SupportProgramJpaRepository repository;
    private final PolicyEligibilityRegistry eligibilityRegistry;

    @Override
    public void run(ApplicationArguments args) {
        syncAll();
    }

    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    public void syncAll() {
        for (PolicyDataPort port : policyDataPorts) {
            try {
                FetchResult result = port.fetch();
                result.eligibilityRules().forEach(eligibilityRegistry::register);
                repository.saveAll(result.programs().stream().map(SupportProgramMapper::toEntity).toList());
                log.info("[{}] {}건 적재 완료", port.sourceName(), result.programs().size());
            } catch (Exception e) {
                log.error("[{}] 데이터 적재 실패, 다른 소스는 계속 진행합니다", port.sourceName(), e);
            }
        }
    }
}
