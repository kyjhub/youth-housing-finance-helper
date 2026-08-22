package com.example.youth_housing_finance.infrastructure.persistence.finlife;

import com.example.youth_housing_finance.domain.loan.calculation.LoanRateOption;
import com.example.youth_housing_finance.domain.loan.calculation.LoanRateOptionProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class FinlifeLoanRateOptionProvider implements LoanRateOptionProvider {

    private final FinlifeLoanOptionJpaRepository optionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<LoanRateOption> findLatest(
            String financialCompanyNumber,
            String financialProductCode
    ) {
        return optionRepository
                .findAllByProduct_FinCoNoAndProduct_FinPrdtCdOrderByRpayTypeAscLendRateTypeAsc(
                        financialCompanyNumber,
                        financialProductCode)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private LoanRateOption toDomain(FinlifeLoanOptionEntity entity) {
        return new LoanRateOption(
                entity.getRpayType(),
                entity.getRpayTypeNm(),
                entity.getLendRateType(),
                entity.getLendRateTypeNm(),
                entity.getLendRateMin(),
                entity.getLendRateMax(),
                entity.getLendRateAvg());
    }
}
