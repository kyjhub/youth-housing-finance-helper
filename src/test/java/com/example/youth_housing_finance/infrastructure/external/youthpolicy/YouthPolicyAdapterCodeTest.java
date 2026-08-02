package com.example.youth_housing_finance.infrastructure.external.youthpolicy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class YouthPolicyAdapterCodeTest {

    private final YouthPolicyAdapter adapter = new YouthPolicyAdapter(null, null, null);

    @ParameterizedTest
    @CsvSource({
            "0055003, 0055003",
            "'0055001, 0055003', 0055003",
            "0013010, 0013010",
            "0049010, 0049010",
            "0011009, 0011009"
    })
    void 제한없음_코드가_포함되어_있는지_확인한다(String rawCodes, String unrestrictedCode) {
        assertThat(adapter.containsCode(rawCodes, unrestrictedCode)).isTrue();
    }

    @Test
    void 나이_최소와_최대가_모두_0이면_제한없음으로_판단한다() {
        assertThat(adapter.isUnrestrictedAgeRange(0, 0)).isTrue();
        assertThat(adapter.isUnrestrictedAgeRange(0, 39)).isFalse();
        assertThat(adapter.isUnrestrictedAgeRange(null, null)).isFalse();
    }

    @Test
    void 소득조건_무관은_연소득_규칙을_적용하지_않는다() {
        assertThat(adapter.shouldApplyAnnualIncomeRule("0043001")).isFalse();
        assertThat(adapter.shouldApplyAnnualIncomeRule("0043002")).isTrue();
        assertThat(adapter.shouldApplyAnnualIncomeRule("0043003")).isFalse();
    }
}
