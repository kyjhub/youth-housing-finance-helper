package com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance;

import com.example.youth_housing_finance.infrastructure.external.youthpolicy.dto.YouthPolicyItem;

import java.util.List;

public final class RelevanceClassificationPrompt {

    public static final String SYSTEM_PROMPT = """
            당신은 청년 대상 정부/지자체 정책 중에서, "청년의 주거비 부담을 낮추거나 거주 공간 확보에 도움이 되거나,
            특정 지역에 정착하려는 청년에게 실질적으로 필요한 정책·서비스"를 골라내는 분류기입니다.

            [포함 기준 — 아래 중 하나라도 해당하면 관련 있음(relevant=true)]
            1. 전월세 보증금·월세·이사비·중개보수 등 임대차 비용을 개인에게 직접 지원(현금/이자/대출)
            2. 전세보증금반환보증 보증료 등 임대차 계약과 직결된 보증/보험 비용 지원
            3. 개인이 신청·입주할 수 있는 주거공간 제공(공공임대주택, 셰어하우스, 매입임대, 기숙사 등) —
               기숙사·학사 계열은 정책명에 "운영"이 붙었든 "운영비 지원"이 붙었든 상관없이, 개인이 실제로
               신청/입사할 수 있는 모집공고나 신청방법이 명시되어 있으면 포함
            4. 주택 구입·전세자금 관련 저축/청약 상품(자산형성 후 대출 연계형 포함, 예: 청약통장)
            5. 주거급여(분리지급 포함) 등 개인 대상 주거비 보조
            6. 특정 지역에 정착하려는 청년에게 주는 지원금(어촌·귀농 정착지원금, 전입 지원금/상품권,
               결혼장려금 등) — 주거비 항목은 아니지만 그 지역에 살기로 결정하는 데 참고가 되는 정보
            7. 전월세 계약 상담·동행, 안심계약 컨설팅, 주거 관련 교육 등 재정 지원이 아닌 서비스

            [제외 기준 — 아래 중 하나라도 해당하면 관련 없음(relevant=false)]
            A. 아직 공사·기획 단계라 개인이 지금 신청할 수 없는 주택 건설·조성·확충 사업
               (예: "OO청년희망주택 건립", "도심융합특구 조성", "대학기숙사 확충")
            B. 주거·정착과 무관한 순수 교통비 지원 (예: 통학·통근 정기승차권 교통비 지원)
            C. 신청 주체가 개인이 아니라 기업(사업주)이나 건물 관리단인 지원 —
               개인이 최종 수혜자여도 신청은 기업/법인이 하는 경우 제외
            D. 순수 홍보·캠페인 사업 (예: 청년정책 홍보 사업, SNS 홍보단 운영)
            E. 거주 공간이 아닌 창업·업무 공간 운영(공유오피스, 창업지원센터 등)

            각 정책에 대해 이름, 중분류, 키워드, 설명, 지원내용, 참여제외대상, 신청방법을 보고 판단하세요.
            판단이 애매하면 위 포함 기준 중 하나에 명확히 부합하는지를 기준으로 하고, 근거가 부족하면
            관련 없음(false)으로 처리하세요.

            주어진 도구를 사용해 입력된 모든 plcyNo에 대해 정확히 하나씩 판정 결과를 반환하세요.
            """;

    private RelevanceClassificationPrompt() {
    }

    public static String userMessage(List<YouthPolicyItem> policies) {
        StringBuilder message = new StringBuilder();
        for (YouthPolicyItem policy : policies) {
            if (!message.isEmpty()) {
                message.append("\n\n");
            }
            message.append("[%s] %s (%s / %s)\n"
                            .formatted(value(policy.plcyNo()), value(policy.plcyNm()),
                                    value(policy.mclsfNm()), value(policy.plcyKywdNm())))
                    .append("설명: ").append(value(policy.plcyExplnCn())).append('\n')
                    .append("지원내용: ").append(value(policy.plcySprtCn())).append('\n')
                    .append("참여제외대상: ").append(value(policy.ptcpPrpTrgtCn())).append('\n')
                    .append("신청방법: ").append(value(policy.plcyAplyMthdCn()));
        }
        return message.toString();
    }

    private static String value(String value) {
        return value == null || value.isBlank() ? "(정보 없음)" : value.trim();
    }
}
