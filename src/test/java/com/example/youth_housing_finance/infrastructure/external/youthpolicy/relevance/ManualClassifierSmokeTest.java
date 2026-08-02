package com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance;

import com.example.youth_housing_finance.infrastructure.external.youthpolicy.dto.YouthPolicyItem;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance.dto.RelevanceVerdict;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * 임시 스모크 테스트. 실제 Claude API를 호출해 배치 1건(정책 10건)으로 관련성 분류가
 * 의도한 대로 동작하는지 눈으로 확인하기 위한 목적. 확인 후 삭제 예정.
 *
 * <p>{@code ./gradlew test}에 포함되면 실행 때마다 실제 API를 호출하게 되어
 * {@code @Disabled} 처리한다. 직접 확인할 때만 이 애너테이션을 잠시 지우고 실행할 것.</p>
 */
@Disabled("실제 Claude API를 호출하는 수동 스모크 테스트. 필요할 때만 애너테이션을 지우고 실행할 것.")
class ManualClassifierSmokeTest {

    @Test
    void classifyRealSamplePolicies() {
        String apiKey = System.getenv("ANTHROPIC_API_KEY");
        ClaudeApiClient client = new ClaudeApiClient(RestClient.builder(), apiKey, "claude-haiku-4-5-20251001");

        List<YouthPolicyItem> samples = List.of(
                // 포함 기대: 월세 직접 지원
                policy("20260513005400213199", "부산 청년 월세 지원", "전월세 및 주거급여 지원", "주거지원",
                        "청년층의 주거비부담 경감을 위해 청년 월세 지원",
                        "지원내용 : 월 최대 20만원, 최대 24개월 지원",
                        "유사사업 참여 중 이거나 수혜이력이 있는 자 등",
                        "복지로 누리집 온라인 신청"),
                // 포함 기대: 청약통장(자산형성+대출연계)
                policy("20260616005400113238", "청년주택드림청약통장", "주택 및 거주지", "주거지원",
                        "저소득 무주택 청년의 주택구입과 자산형성을 지원하기 위하여 재형 기능을 강화한 청약통장 도입",
                        "이자율 최대 4.5%, 소득기준 연 5,000만원, 무주택자, 월 100만원 한도 납입",
                        "", ""),
                // 제외 기대: 건설/조성 중인 인프라 사업
                policy("20260504005400213132", "생활권 보행환경 종합정비사업", "주택 및 거주지", "주거지원",
                        "민선 8기 공약사업 대학로 조성 관련 대학로 특화거리 조성 및 보행안전도로 조성",
                        "대학로 특화거리 조성 및 보행안전도로 조성",
                        "제한없음", "별도문의"),
                // 포함 기대(재검토 확정): 지역 정착지원금
                policy("20260504005400213017", "서산시 청년어촌정착지원사업", "주택 및 거주지", "보조금",
                        "창업 초기 청년 수산업 경영인의 안정적인 어촌 정착을 지원",
                        "3년간 매월 어촌정착금 지원",
                        "만 18세 이상~40세 미만, 어업 및 양식업 경력 3년이하의 독립경영자",
                        "접수-심의-면접-선정"),
                // 포함 기대(재검토 확정): 전입지원 상품권
                policy("20250430005400212987", "공주시 전입지원사업", "주택 및 거주지", "보조금",
                        "전입자에 대한 경제적지원을 통하여 지역 정착 효과 및 지역경제 활성화 도모",
                        "3만원 상당의 온누리상품권 및 공주페이 지급",
                        "해당없음", "전입신고 및 전입지원금 신청서 제출"),
                // 제외 기대: 기업(사업주) 신청형 기숙사비 지원
                policy("20260413005400212693", "울산 청년 웰스테이 지원", "기숙사", "보조금,주거지원",
                        "청년 근로자의 안정적인 거주환경 조성을 통한 중소기업 고용안정 및 주거비 지원",
                        "사업대상: 관내 중소기업(기숙사 제공기업). 사업주 명의로 임차한 기숙사의 임차료(월세) 80% 지원",
                        "", ""),
                // 포함 기대(재검토 확정): 상담/컨설팅 서비스
                policy("20250115005400210264", "전월세 안심계약 매니저 사업", "주택 및 거주지", "청년가장",
                        "신청자격: 부산진구 거주자 또는 거주예정자. 대상물건: 부산진구 내 주거용 건물. 대상계약: 전세 또는 월세 계약",
                        "제공서비스: 전세사기 예방상담, 주거지 환경분석, 현장 안심동행, 주거지원 정책안내",
                        "", "051-605-4765 전화신청 또는 부산진구청 홈페이지"),
                // 제외 기대: 순수 홍보 사업
                policy("20250903005400211615", "청년정책 홍보 사업", "주택 및 거주지", "주거지원",
                        "청년정책 홍보단 운영, 청년정책 웹진 제작, 청년정책 캠페인을 통해 청년정책 인지도 확산 및 사업 효과성 제고",
                        "SNS 및 커뮤니티 운영 등 온오프라인 홍보. 관내 3개 대학교 청년정책 홍보 동아리 운영",
                        "", "세종청년플랫폼, 센터 SNS, 카카오 채널 등 가입자 및 구독자 대상 정보 제공"),
                // 제외 기대: 거주공간 아닌 창업/업무공간 운영
                policy("20260330005400212325", "청년인큐베이팅공유공간 운영", "주택 및 거주지", "주거지원",
                        "목적: 청년창업가 인큐베이팅 지원. 대상: 지역 청년",
                        "교육공간 및 사무공간, 실험실 등 운영 지원",
                        "", ""),
                // 애매 케이스: 기숙사 계열인데 신청방법이 비어있음 — 결과 직접 확인 대상
                policy("20250917005400211730", "남명학사 운영비 지원", "기숙사", "주거지원",
                        "성장 가능성이 풍부한 도내 출신 대학생에 기숙사 제공으로 면학 여건 제공 및 지역 인재 육성 도모",
                        "(서울관) 보호자 도 1년 이상 거주, (창원관) 보호자 또는 학생 도 거주. 연령기준: 대학생. "
                                + "소득기준: 심사 시 생활수준 반영. 남명학사 운영비 지원 및 입사생 모집·선발 운영",
                        "", "")
        );

        List<RelevanceVerdict> verdicts = client.classify(samples);
        verdicts.forEach(v -> System.out.println(v.plcyNo() + " -> relevant=" + v.relevant()));
    }

    private static YouthPolicyItem policy(String plcyNo, String plcyNm, String mclsfNm, String plcyKywdNm,
                                           String plcyExplnCn, String plcySprtCn, String ptcpPrpTrgtCn,
                                           String plcyAplyMthdCn) {
        return new YouthPolicyItem(
                plcyNo,             // plcyNo
                "",                 // bscPlanCycl
                "",                 // bscPlanPlcyWayNo
                "",                 // bscPlanFcsAsmtNo
                "",                 // bscPlanAsmtNo
                "",                 // pvsnInstGroupCd
                "",                 // plcyPvsnMthdCd
                "",                 // plcyAprvSttsCd
                plcyNm,             // plcyNm
                plcyKywdNm,         // plcyKywdNm
                plcyExplnCn,        // plcyExplnCn
                "주거",              // lclsfNm
                mclsfNm,            // mclsfNm
                plcySprtCn,         // plcySprtCn
                "",                 // sprvsnInstCd
                "",                 // sprvsnInstCdNm
                "",                 // sprvsnInstPicNm
                "",                 // operInstCd
                "",                 // operInstCdNm
                "",                 // operInstPicNm
                "",                 // sprtSclLmtYn
                "",                 // aplyPrdSeCd
                "",                 // bizPrdSeCd
                "",                 // bizPrdBgngYmd
                "",                 // bizPrdEndYmd
                "",                 // bizPrdEtcCn
                plcyAplyMthdCn,     // plcyAplyMthdCn
                "",                 // srngMthdCn
                "",                 // aplyUrlAddr
                "",                 // sbmsnDcmntCn
                "",                 // etcMttrCn
                "",                 // refUrlAddr1
                "",                 // refUrlAddr2
                "",                 // sprtSclCnt
                "",                 // sprtArvlSeqYn
                "",                 // sprtTrgtMinAge
                "",                 // sprtTrgtMaxAge
                "",                 // sprtTrgtAgeLmtYn
                "",                 // mrgSttsCd
                "",                 // earnCndSeCd
                "",                 // earnMinAmt
                "",                 // earnMaxAmt
                "",                 // earnEtcCn
                "",                 // addAplyQlfcCndCn
                ptcpPrpTrgtCn,      // ptcpPrpTrgtCn
                "",                 // inqCnt
                "",                 // rgtrInstCd
                "",                 // rgtrInstCdNm
                "",                 // rgtrUpInstCd
                "",                 // rgtrUpInstCdNm
                "",                 // rgtrHghrkInstCd
                "",                 // rgtrHghrkInstCdNm
                "",                 // zipCd
                "",                 // plcyMajorCd
                "",                 // jobCd
                "",                 // schoolCd
                "",                 // aplyYmd
                "",                 // frstRegDt
                "",                 // lastMdfcnDt
                ""                  // sbizCd
        );
    }
}
