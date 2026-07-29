package com.example.youth_housing_finance.infrastructure.persistence.loan;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanProductJpaRepository
        extends JpaRepository<LoanProductEntity, String> {
}
