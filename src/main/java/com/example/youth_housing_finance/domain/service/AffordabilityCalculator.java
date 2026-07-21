package com.example.youth_housing_finance.domain.service;

import com.example.youth_housing_finance.domain.model.AffordabilityResult;
import com.example.youth_housing_finance.domain.model.DesiredHousing;
import com.example.youth_housing_finance.domain.model.MarketPriceReference;
import com.example.youth_housing_finance.domain.model.UserProfile;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 소득 대비 주거비 30% 룰을 기준으로 적정성을 진단한다. 전세 보증금은 전월세전환율로
 * 월세 환산해 월 주거비에 합산한다. 시세 데이터(marketReference)는 호출자가 주입하며,
 * 이 클래스는 시세를 어디서(MOLIT 어댑터든 fixture든) 가져왔는지 알지 못한다.
 */
@Service
public class AffordabilityCalculator {

    // TODO(미검증 placeholder): 아래 두 상수는 사용자가 확정해준 값이 아니라 Claude가 임의로
    // 정한 예시 수치다. 실제 기준(소득 대비 주거비 상한 기준, 최신 전월세전환율)으로 교체 필요.
    private static final BigDecimal RENT_TO_INCOME_LIMIT = new BigDecimal("0.30");
    private static final BigDecimal ANNUAL_DEPOSIT_CONVERSION_RATE = new BigDecimal("0.055");
    private static final int MONTHS_PER_YEAR = 12;

    public AffordabilityResult diagnose(UserProfile profile, DesiredHousing desiredHousing, MarketPriceReference marketReference) {
        BigDecimal monthlyIncome = profile.annualIncome()
                .divide(BigDecimal.valueOf(MONTHS_PER_YEAR), 2, RoundingMode.HALF_UP);

        BigDecimal depositMonthlyEquivalent = desiredHousing.deposit()
                .multiply(ANNUAL_DEPOSIT_CONVERSION_RATE)
                .divide(BigDecimal.valueOf(MONTHS_PER_YEAR), 2, RoundingMode.HALF_UP);

        BigDecimal monthlyHousingCost = desiredHousing.monthlyRent().add(depositMonthlyEquivalent);

        BigDecimal rentToIncomeRatio = monthlyIncome.signum() == 0
                ? BigDecimal.ONE
                : monthlyHousingCost.divide(monthlyIncome, 4, RoundingMode.HALF_UP);

        boolean affordable = rentToIncomeRatio.compareTo(RENT_TO_INCOME_LIMIT) <= 0;

        boolean aboveMarketAverage = marketReference != null
                && (desiredHousing.deposit().compareTo(marketReference.medianDeposit()) > 0
                        || desiredHousing.monthlyRent().compareTo(marketReference.medianMonthlyRent()) > 0);

        return new AffordabilityResult(monthlyHousingCost, rentToIncomeRatio, affordable, aboveMarketAverage);
    }
}
