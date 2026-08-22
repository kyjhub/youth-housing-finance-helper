package com.example.youth_housing_finance.presentation.loan;

import com.example.youth_housing_finance.application.loan.LoanReferenceDataService.LawdCodeOption;
import com.example.youth_housing_finance.application.loan.LoanReferenceDataService.LegalDongCodeOption;
import com.example.youth_housing_finance.application.loan.LoanReferenceDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reference-data")
@RequiredArgsConstructor
public class LoanReferenceDataController {

    private final LoanReferenceDataService referenceDataService;

    @GetMapping("/lawd-codes")
    public List<LawdCodeOption> lawdCodes() {
        return referenceDataService.lawdCodes();
    }

    @GetMapping("/legal-dong-codes")
    public List<LegalDongCodeOption> legalDongCodes(
            @RequestParam(defaultValue = "") String query
    ) {
        return referenceDataService.searchLegalDongCodes(query);
    }
}
