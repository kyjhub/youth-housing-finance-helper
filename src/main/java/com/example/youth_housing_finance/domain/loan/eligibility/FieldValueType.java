package com.example.youth_housing_finance.domain.loan.eligibility;

import java.util.Set;

/**
 * 규칙 필드가 담는 값의 종류. 허용 연산자는 값 종류에서 결정되므로 여기에 함께 둔다.
 */
public enum FieldValueType {

    NUMBER(Set.of("EQ", "IN", "LT", "LTE", "GT", "GTE", "BETWEEN")),
    DATE(Set.of("EQ", "IN", "LT", "LTE", "GT", "GTE", "BETWEEN", "WITHIN_YEARS")),
    BOOLEAN(Set.of("EQ", "IN")),
    ENUM(Set.of("EQ", "IN")),
    STRING(Set.of("EQ", "IN"));

    private final Set<String> allowedOperators;

    FieldValueType(Set<String> allowedOperators) {
        this.allowedOperators = allowedOperators;
    }

    public Set<String> allowedOperators() {
        return allowedOperators;
    }
}
