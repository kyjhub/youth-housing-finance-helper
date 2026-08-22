package com.example.youth_housing_finance.infrastructure.persistence.finlife;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface FinlifeLoanOptionJpaRepository extends JpaRepository<FinlifeLoanOptionEntity, Long> {

    List<FinlifeLoanOptionEntity> findAllByProduct_ProgramIdIn(Collection<String> programIds);

    List<FinlifeLoanOptionEntity> findAllByProduct_FinCoNoAndProduct_FinPrdtCdOrderByRpayTypeAscLendRateTypeAsc(
            String finCoNo,
            String finPrdtCd);
}
