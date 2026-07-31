package com.example.youth_housing_finance.domain.loan.calculation;

import java.util.List;

public interface LoanRateOptionProvider {

    List<LoanRateOption> findLatest(
            String financialCompanyNumber,
            String financialProductCode);
}
