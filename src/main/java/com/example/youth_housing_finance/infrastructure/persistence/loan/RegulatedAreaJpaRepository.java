package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.RegulationType;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegulatedAreaJpaRepository
        extends JpaRepository<RegulatedAreaEntity, Long> {

    boolean existsByRegulationTypeAndLawdCode(
            RegulationType regulationType,
            LawdCode lawdCode);
}
