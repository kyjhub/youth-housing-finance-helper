package com.example.youth_housing_finance.infrastructure.persistence.loan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LegalDongCodeJpaRepository
        extends JpaRepository<LegalDongCodeEntity, String> {

    List<LegalDongCodeEntity>
            findTop30ByNameContainingOrCodeStartingWithOrderByNameAscCodeAsc(
                    String name,
                    String code
            );
}
