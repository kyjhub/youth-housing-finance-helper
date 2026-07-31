package com.example.youth_housing_finance.infrastructure.persistence.loan;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanProductCalculationPolicyJpaRepository
        extends JpaRepository<LoanProductCalculationPolicyEntity, String> {
}
