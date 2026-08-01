package com.example.youth_housing_finance.presentation.loan;

import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LegalDongCodeJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/reference-data")
@RequiredArgsConstructor
public class LoanReferenceDataController {

    private final LegalDongCodeJpaRepository legalDongCodeRepository;

    @GetMapping("/lawd-codes")
    public List<LawdCodeOption> lawdCodes() {
        return Arrays.stream(LawdCode.values())
                .map(code -> new LawdCodeOption(
                        code.code(),
                        code.regionGroup() + " " + code.districtName()))
                .sorted(Comparator.comparing(LawdCodeOption::label)
                        .thenComparing(LawdCodeOption::code))
                .toList();
    }

    @GetMapping("/legal-dong-codes")
    public List<LegalDongCodeOption> legalDongCodes(
            @RequestParam(defaultValue = "") String query
    ) {
        String normalizedQuery = query.trim();
        if (normalizedQuery.isEmpty()) {
            return List.of();
        }

        return legalDongCodeRepository
                .findTop30ByNameContainingOrCodeStartingWithOrderByNameAscCodeAsc(
                        normalizedQuery,
                        normalizedQuery)
                .stream()
                .map(code -> new LegalDongCodeOption(
                        code.getCode(),
                        code.getName()))
                .toList();
    }

    public record LawdCodeOption(
            String code,
            String label
    ) {
    }

    public record LegalDongCodeOption(
            String code,
            String name
    ) {
    }
}
