package com.example.youth_housing_finance.infrastructure.external.finlife;

import com.example.youth_housing_finance.infrastructure.external.finlife.dto.FinlifeRentLoanResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class FinlifeRentLoanClient {

    private static final String ENDPOINT =
            "https://finlife.fss.or.kr/finlifeapi/rentHouseLoanProductsSearch.json";
    private static final Map<String, String> ERROR_MESSAGES = Map.ofEntries(
            Map.entry("010", "미등록 인증키"),
            Map.entry("011", "중지된 인증키"),
            Map.entry("012", "삭제된 인증키"),
            Map.entry("013", "샘플 인증키"),
            Map.entry("020", "일일검색 허용횟수 초과"),
            Map.entry("021", "허용된 IP가 아님"),
            Map.entry("100", "필수 요청변수 누락"),
            Map.entry("101", "부적절한 요청변수 값"),
            Map.entry("900", "정의되지 않은 내부 오류")
    );

    private final RestClient restClient;
    private final String apiKey;

    public FinlifeRentLoanClient(
            RestClient.Builder restClientBuilder,
            @Value("${app.finlife.api-key:}") String apiKey) {
        this.restClient = restClientBuilder.build();
        this.apiKey = apiKey;
    }

    public FinlifeRentLoanResponse search(String topFinGrpNo, int pageNo) {
        validateConfiguration();

        FinlifeRentLoanResponse response = restClient.get()
                .uri(ENDPOINT + "?auth={auth}&topFinGrpNo={topFinGrpNo}&pageNo={pageNo}",
                        apiKey, topFinGrpNo, pageNo)
                .retrieve()
                .body(FinlifeRentLoanResponse.class);

        return validateResponse(response);
    }

    private FinlifeRentLoanResponse validateResponse(FinlifeRentLoanResponse response) {
        if (response == null || response.result() == null) {
            throw new IllegalStateException("Finlife 전세자금대출 API가 빈 응답을 반환했습니다");
        }

        String errorCode = response.result().err_cd();
        if (!"000".equals(errorCode)) {
            String documentedMessage = ERROR_MESSAGES.getOrDefault(errorCode, "알 수 없는 오류");
            throw new IllegalStateException(
                    "Finlife 전세자금대출 API 호출 실패: code=%s, message=%s, detail=%s"
                            .formatted(errorCode, documentedMessage, response.result().err_msg()));
        }

        return response;
    }

    private void validateConfiguration() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("FINLIFE_API_KEY가 설정되지 않았습니다");
        }
    }
}
