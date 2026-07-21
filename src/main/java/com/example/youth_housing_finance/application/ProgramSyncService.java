package com.example.youth_housing_finance.application;

import com.example.youth_housing_finance.domain.model.SupportProgram;
import com.example.youth_housing_finance.domain.port.PolicyDataPort;
import com.example.youth_housing_finance.infrastructure.persistence.SupportProgramJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.SupportProgramMapper;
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
public class ProgramSyncService implements ApplicationRunner {

    private final List<PolicyDataPort> policyDataPorts;
    private final SupportProgramJpaRepository repository;

    public ProgramSyncService(List<PolicyDataPort> policyDataPorts, SupportProgramJpaRepository repository) {
        this.policyDataPorts = policyDataPorts;
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        syncAll();
    }

    @Scheduled(cron = "0 0 4 * * *")
    public void syncAll() {
        for (PolicyDataPort port : policyDataPorts) {
            try {
                List<SupportProgram> programs = port.fetch();
                repository.saveAll(programs.stream().map(SupportProgramMapper::toEntity).toList());
                log.info("[{}] {}건 적재 완료", port.sourceName(), programs.size());
            } catch (Exception e) {
                log.error("[{}] 데이터 적재 실패, 다른 소스는 계속 진행합니다", port.sourceName(), e);
            }
        }
    }
}
