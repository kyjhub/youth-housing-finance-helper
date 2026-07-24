package com.example.youth_housing_finance.infrastructure.external.financialproduct;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SeedFinancialProductJpaRepository
        extends JpaRepository<SeedFinancialProductEntity, String> {
}
