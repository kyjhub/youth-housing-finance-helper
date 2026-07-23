package com.example.youth_housing_finance.infrastructure.external.financialproduct;

import com.example.youth_housing_finance.domain.model.SupportProgram;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FinancialProductSeedAdapterTest {

    private final FinancialProductSeedAdapter adapter = new FinancialProductSeedAdapter(new ObjectMapper());

    @Test
    void 시드_JSON을_SupportProgram_목록으로_읽는다() {
        List<SupportProgram> programs = adapter.fetch().programs();

        assertThat(programs).extracting(SupportProgram::programId)
                .contains("BEOTIMOK", "YOUTH_MONTHLY_RENT");
    }
}
