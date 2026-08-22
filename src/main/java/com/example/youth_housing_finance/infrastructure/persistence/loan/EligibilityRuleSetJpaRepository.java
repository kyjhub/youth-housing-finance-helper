package com.example.youth_housing_finance.infrastructure.persistence.loan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EligibilityRuleSetJpaRepository
        extends JpaRepository<EligibilityRuleSetEntity, String> {

    Optional<EligibilityRuleSetEntity> findByProduct_IdAndVersion(
            String productId,
            Integer version);

    Optional<EligibilityRuleSetEntity> findFirstByProduct_IdOrderByVersionDesc(String productId);
}
