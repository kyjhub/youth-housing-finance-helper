package com.example.youth_housing_finance.domain.loan.authoring;

import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleLanguageRegistry;

/**
 * 대출상품 공식 페이지 URL로부터 자격요건 규칙 초안을 추출하는 확장 경계.
 * 구현체는 페이지 내용을 우리가 직접 넘기지 않고 스스로(예: AI의 웹 조회 기능) 읽어들인다.
 */
public interface EligibilityRuleExtractor {

    EligibilityRuleExtractionResult extract(String officialUrl, EligibilityRuleLanguageRegistry registry);
}
