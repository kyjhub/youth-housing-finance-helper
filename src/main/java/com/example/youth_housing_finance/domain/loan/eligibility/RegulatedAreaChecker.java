package com.example.youth_housing_finance.domain.loan.eligibility;

import com.example.youth_housing_finance.domain.loan.model.RegulationType;
import com.example.youth_housing_finance.domain.model.LawdCode;

public interface RegulatedAreaChecker {

    boolean isRegulated(LawdCode lawdCode, RegulationType regulationType);
}
