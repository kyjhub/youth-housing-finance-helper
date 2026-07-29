package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.eligibility.RegulatedAreaChecker;
import com.example.youth_housing_finance.domain.loan.model.RegulationType;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaRegulatedAreaChecker implements RegulatedAreaChecker {

    private final RegulatedAreaJpaRepository repository;

    @Override
    public boolean isRegulated(
            LawdCode lawdCode,
            RegulationType regulationType
    ) {
        return repository.existsByRegulationTypeAndLawdCode(
                regulationType,
                lawdCode);
    }
}
