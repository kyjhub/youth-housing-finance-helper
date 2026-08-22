package com.example.youth_housing_finance.infrastructure.external.loaneligibility;

import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityFieldDefinition;
import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleLanguageRegistry;
import com.example.youth_housing_finance.domain.loan.eligibility.FieldValueType;

public final class EligibilityRuleExtractionPrompt {

    private static final String FEW_SHOT_EXAMPLES = """
            [예시 1 — 신청자 조건과 대상주택 조건이 각각 하나의 ALL_OF로 묶인 단순한 경우]
            {
              "ruleDefinition": {
                "type": "ALL_OF",
                "children": [
                  {
                    "type": "ALL_OF",
                    "category": "APPLICANT",
                    "children": [
                      { "type": "CONDITION", "field": "AGE", "operator": "BETWEEN", "expectedValue": { "min": 19, "max": 34 } },
                      { "type": "CONDITION", "field": "ANNUAL_INCOME", "operator": "LTE", "expectedValue": 50000000 },
                      { "type": "CONDITION", "field": "NET_ASSET", "operator": "LTE", "expectedValue": 345000000 },
                      { "type": "CONDITION", "field": "ALL_HOUSEHOLD_MEMBERS_HOMELESS", "operator": "EQ", "expectedValue": true },
                      { "type": "CONDITION", "field": "CURRENT_HOUSEHOLD_ROLE", "operator": "IN", "expectedValue": ["HEAD", "EXPECTED_HEAD"] },
                      { "type": "CONDITION", "field": "IS_SINGLE_HOUSEHOLD_HEAD", "operator": "EQ", "expectedValue": true }
                    ]
                  },
                  {
                    "type": "ALL_OF",
                    "category": "TARGET_HOUSE",
                    "children": [
                      { "type": "CONDITION", "field": "TARGET_HOUSE_EXCLUSIVE_AREA", "operator": "LTE", "expectedValue": 60 },
                      { "type": "CONDITION", "field": "TARGET_HOUSE_DEPOSIT", "operator": "LTE", "expectedValue": 65000000 },
                      { "type": "CONDITION", "field": "TARGET_HOUSE_MONTHLY_RENT", "operator": "LTE", "expectedValue": 700000 }
                    ]
                  }
                ]
              },
              "supportedHousingTypes": ["JEONSE", "WOLSE"],
              "cautionText": "중복대출, 임대차계약, 신용도 등 추가 조건은 공식 안내와 취급은행에서 확인해야 합니다.",
              "unsupportedConditions": []
            }

            [예시 2 — ANY_OF/NOT로 대체 조건을 표현하고, 소유 주택 관련 파생 필드를 사용하는 경우]
            {
              "ruleDefinition": {
                "type": "ALL_OF",
                "children": [
                  {
                    "type": "ALL_OF",
                    "category": "APPLICANT",
                    "children": [
                      { "type": "CONDITION", "field": "AGE", "operator": "GTE", "expectedValue": 19 },
                      {
                        "type": "ANY_OF",
                        "children": [
                          { "type": "CONDITION", "category": "NO_HOME", "field": "ALL_HOUSEHOLD_MEMBERS_HOMELESS", "operator": "EQ", "expectedValue": true },
                          {
                            "type": "ALL_OF",
                            "category": "ONE_HOME",
                            "children": [
                              { "type": "CONDITION", "field": "OWNED_HOME_COUNT", "operator": "EQ", "expectedValue": 1 },
                              {
                                "type": "NOT",
                                "children": [
                                  {
                                    "type": "ALL_OF",
                                    "category": "RESTRICTED_ONE_HOME",
                                    "children": [
                                      { "type": "CONDITION", "field": "OWNED_HOME_TYPE", "operator": "EQ", "expectedValue": "APARTMENT" },
                                      { "type": "CONDITION", "field": "OWNED_HOME_IS_SPECULATIVE_OR_OVERHEATED_AREA", "operator": "EQ", "expectedValue": true },
                                      { "type": "CONDITION", "field": "OWNED_HOME_PRICE", "operator": "GT", "expectedValue": 300000000 },
                                      { "type": "CONDITION", "field": "OWNED_HOME_PURCHASE_DATE", "operator": "GTE", "expectedValue": "2020-07-10" }
                                    ]
                                  }
                                ]
                              }
                            ]
                          }
                        ]
                      }
                    ]
                  },
                  {
                    "type": "ANY_OF",
                    "category": "TARGET_HOUSE",
                    "children": [
                      {
                        "type": "ALL_OF",
                        "category": "METROPOLITAN",
                        "children": [
                          { "type": "CONDITION", "field": "TARGET_HOUSE_IS_METROPOLITAN", "operator": "EQ", "expectedValue": true },
                          { "type": "CONDITION", "field": "TARGET_HOUSE_DEPOSIT", "operator": "LTE", "expectedValue": 700000000 }
                        ]
                      },
                      {
                        "type": "ALL_OF",
                        "category": "NON_METROPOLITAN",
                        "children": [
                          { "type": "CONDITION", "field": "TARGET_HOUSE_IS_METROPOLITAN", "operator": "EQ", "expectedValue": false },
                          { "type": "CONDITION", "field": "TARGET_HOUSE_DEPOSIT", "operator": "LTE", "expectedValue": 500000000 }
                        ]
                      }
                    ]
                  }
                ]
              },
              "supportedHousingTypes": ["JEONSE"],
              "cautionText": "보증부 월세계약은 한국주택금융공사가 고시하는 전월세전환율로 환산한 임차보증금을 적용합니다. 임대차계약 기간, 전세대출 대환 신청기간, 개인신용평점, 대상주택의 권리침해 여부, 선순위채권 및 주택가격 요건 등 추가 조건은 우리은행과 한국주택금융공사의 공식 안내에서 확인해야 합니다.",
              "unsupportedConditions": []
            }
            """;

    private EligibilityRuleExtractionPrompt() {
    }

    public static String systemPrompt(EligibilityRuleLanguageRegistry registry) {
        return """
                당신은 대출상품의 공식 안내 페이지 URL을 읽고, 그 안의 신청자격 조건을 정해진 규칙 언어(JSON)로
                구조화하는 역할을 합니다.

                [작업 순서]
                1. 반드시 web_fetch 도구로 주어진 공식 URL의 내용을 먼저 읽으세요. 페이지를 읽지 않고 답하지 마세요.
                2. 페이지에서 신청자격 조건을 찾아 아래 [지원하는 필드/연산자 카탈로그]에 있는 필드와 연산자만
                   사용해 규칙 트리로 표현하세요.
                3. 카탈로그에 없는 필드/연산자가 필요한 조건(예: 서류 제출, 기관 심사, 사용자가 직접 입력해야 하는
                   정보 등 자동 판정이 불가능한 조건)은 억지로 끼워 맞추지 말고 unsupportedConditions에
                   원문 그대로와 이유를 남기세요. 조건을 조용히 누락시키지 마세요.
                4. cautionText에는 규칙 트리로 표현하지 못한 조건, 확인이 더 필요한 사항을 요약해 반드시 작성하세요.
                5. 최종 결과는 반드시 report_eligibility_rules 도구를 호출해서 보고하세요.

                [규칙 트리 구조]
                - 노드 타입은 ALL_OF, ANY_OF, NOT, CONDITION 네 가지뿐입니다.
                - ALL_OF/ANY_OF는 children 배열(1개 이상)을 가지고, NOT은 children 배열에 자식을 정확히 1개만 가집니다.
                - CONDITION은 field, operator, expectedValue를 가집니다.
                - 최상위(top-level) 노드는 ALL_OF이고, 그 children 중 category가 "APPLICANT"인 자식이 정확히 1개
                  있어야 합니다(신청자 조건 묶음). 대상주택 조건이 있다면 category가 "TARGET_HOUSE"인 자식을
                  추가하세요.
                - 노드에는 선택적으로 category(문자열)를 붙여 의미 있는 묶음을 표시할 수 있습니다.

                [지원하는 필드/연산자 카탈로그]
                %s

                [연산자 의미]
                EQ(같음), IN(목록 중 하나), LT(미만), LTE(이하), GT(초과), GTE(이상),
                BETWEEN(min/max 사이, 양끝 포함, {"min":..,"max":..} 형태),
                WITHIN_YEARS(기준일로부터 N년 이내, 날짜 필드에만 사용)
                "미만"과 "이하", "초과"와 "이상"을 구분해 그대로 옮기세요. 값을 ±1 해서 근사하지 마세요
                (예: "만 25세 미만"은 AGE LTE 24가 아니라 AGE LT 25).

                [예시 — 반드시 이 형태를 따를 것]
                %s
                """.formatted(fieldCatalog(registry), FEW_SHOT_EXAMPLES);
    }

    public static String userMessage(String officialUrl) {
        return "다음 대출상품의 공식 안내 페이지를 읽고 신청자격 규칙을 추출해 주세요: " + officialUrl;
    }

    private static String fieldCatalog(EligibilityRuleLanguageRegistry registry) {
        StringBuilder catalog = new StringBuilder();
        for (EligibilityFieldDefinition definition : registry.allFieldDefinitions().values()) {
            catalog.append("- ").append(definition.field())
                    .append(" (").append(definition.valueType())
                    .append(", scope=").append(definition.scope()).append(")")
                    .append(" 허용 연산자: ").append(String.join(",", definition.allowedOperators()));
            if (definition.valueType() == FieldValueType.ENUM && definition.enumType() != null) {
                catalog.append(" 허용 값: ").append(enumConstants(definition.enumType()));
            }
            catalog.append('\n');
        }
        return catalog.toString();
    }

    private static String enumConstants(Class<? extends Enum<?>> enumType) {
        StringBuilder builder = new StringBuilder();
        for (Enum<?> constant : enumType.getEnumConstants()) {
            if (!builder.isEmpty()) {
                builder.append(',');
            }
            builder.append(constant.name());
        }
        return builder.toString();
    }
}
