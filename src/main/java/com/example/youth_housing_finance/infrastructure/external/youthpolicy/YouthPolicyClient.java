package com.example.youth_housing_finance.infrastructure.external.youthpolicy;

import com.example.youth_housing_finance.infrastructure.external.youthpolicy.dto.YouthPolicyApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class YouthPolicyClient {

    private static final String ENDPOINT = "https://www.youthcenter.go.kr/go/ythip/getPlcy";

    private final RestClient restClient;
    private final String serviceKey;

    public YouthPolicyClient(RestClient.Builder restClientBuilder,
                             @Value("${app.youth-policy.service-key:}") String serviceKey) {
        this.restClient = restClientBuilder.build();
        this.serviceKey = serviceKey;
    }

    public YouthPolicyApiResponse searchList(int pageNum, int pageSize) {
        validateConfiguration();
        YouthPolicyApiResponse response = restClient.get()
                .uri(ENDPOINT + "?apiKeyNm={apiKeyNm}&rtnType=json&pageType=1"
                                + "&pageNum={pageNum}&pageSize={pageSize}&lclsfNm={lclsfNm}",
                        serviceKey, pageNum, pageSize, "주거")
                .retrieve()
                .body(YouthPolicyApiResponse.class);
        return validateResponse(response);
    }

    public YouthPolicyApiResponse fetchDetail(String policyNumber) {
        validateConfiguration();
        YouthPolicyApiResponse response = restClient.get()
                .uri(ENDPOINT + "?apiKeyNm={apiKeyNm}&rtnType=json&pageType=2&plcyNo={plcyNo}",
                        serviceKey, policyNumber)
                .retrieve()
                .body(YouthPolicyApiResponse.class);
        return validateResponse(response);
    }

    private YouthPolicyApiResponse validateResponse(YouthPolicyApiResponse response) {
        if (response == null) {
            throw new IllegalStateException("온통청년 API가 빈 응답을 반환했습니다");
        }
        if (!Integer.valueOf(200).equals(response.resultCode())) {
            throw new IllegalStateException("온통청년 API 호출 실패: code=%s, message=%s"
                    .formatted(response.resultCode(), response.resultMessage()));
        }
        if (response.result() == null || response.result().youthPolicyList() == null) {
            throw new IllegalStateException("온통청년 API 응답 구조가 올바르지 않습니다");
        }
        return response;
    }

    private void validateConfiguration() {
        if (serviceKey == null || serviceKey.isBlank()) {
            throw new IllegalStateException("YOUTH_POLICY_API_KEY가 설정되지 않았습니다");
        }
    }
}
