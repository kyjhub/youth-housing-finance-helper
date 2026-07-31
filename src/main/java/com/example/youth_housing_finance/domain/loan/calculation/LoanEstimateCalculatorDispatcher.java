package com.example.youth_housing_finance.domain.loan.calculation;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class LoanEstimateCalculatorDispatcher {

    private final List<LoanEstimateCalculator> calculators;

    public LoanEstimateCalculatorDispatcher(List<LoanEstimateCalculator> calculators) {
        this.calculators = List.copyOf(calculators);
    }

    public LoanInterestEstimate calculate(LoanCalculationContext context) {
        Objects.requireNonNull(context, "대출 계산 컨텍스트는 null일 수 없습니다");
        LoanCalculationType type = Objects.requireNonNull(
                context.calculationPolicy(),
                "대출상품 계산 정책은 null일 수 없습니다").calculationType();
        List<LoanEstimateCalculator> supported = calculators.stream()
                .filter(calculator -> calculator.supports(type))
                .toList();
        if (supported.size() != 1) {
            throw new IllegalStateException(
                    "계산 유형을 처리할 계산기는 정확히 하나여야 합니다: " + type);
        }
        return supported.get(0).calculate(context);
    }
}
