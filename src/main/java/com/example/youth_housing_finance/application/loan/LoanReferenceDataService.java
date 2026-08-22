package com.example.youth_housing_finance.application.loan;

import com.example.youth_housing_finance.domain.model.LawdCode;
import com.example.youth_housing_finance.infrastructure.persistence.loan.LegalDongCodeJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * 화면의 지역 선택·검색에 쓰이는 참조 데이터를 제공한다.
 */
@Service
@RequiredArgsConstructor
public class LoanReferenceDataService {

    private final LegalDongCodeJpaRepository legalDongCodeRepository;

    public List<LawdCodeOption> lawdCodes() {
        return Arrays.stream(LawdCode.values())
                .map(code -> new LawdCodeOption(
                        code.code(),
                        code.regionGroup() + " " + code.districtName()))
                .sorted(Comparator.comparing(LawdCodeOption::label)
                        .thenComparing(LawdCodeOption::code))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LegalDongCodeOption> searchLegalDongCodes(String query) {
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
