package com.example.youth_housing_finance.infrastructure.external.molit.apartment;

import com.example.youth_housing_finance.infrastructure.external.molit.apartment.dto.MolitAptRentResponse;
import com.example.youth_housing_finance.infrastructure.external.molit.apartment.dto.MolitAptRentResponse.Item;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
public class MolitAptRentClient {
    private static final String SUCCESS_CODE = "000";
    private static final String NO_DATA_CODE = "03";
    private static final String ENDPOINT =
            "https://apis.data.go.kr/1613000/RTMSDataSvcAptRent/getRTMSDataSvcAptRent";
    private static final int PAGE_SIZE = 100;
    private static final DateTimeFormatter DEAL_YMD_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");

    private final RestClient restClient;
    private final XmlMapper xmlMapper;
    private final String serviceKey;

    public MolitAptRentClient(RestClient.Builder restClientBuilder, XmlMapper xmlMapper,
                              @Value("${app.data-go-kr.service-key:}") String serviceKey) {
        this.restClient = restClientBuilder.build();
        this.xmlMapper = xmlMapper;
        this.serviceKey = serviceKey;
    }

    public List<Item> fetchAll(String lawdCd, YearMonth dealYmd) {
        validateConfiguration();

        List<Item> allItems = new ArrayList<>();
        int pageNo = 1;
        int totalCount;
        do {
            MolitAptRentResponse response = fetchPage(lawdCd, dealYmd, pageNo);
            if (!validateResponse(response, lawdCd, dealYmd)) {
                return List.copyOf(allItems);
            }

            MolitAptRentResponse.Body body = response.body();
            if (body.items() != null && body.items().item() != null) {
                allItems.addAll(body.items().item());
            }
            totalCount = body.totalCount();
            pageNo++;
        } while ((long) (pageNo - 1) * PAGE_SIZE < totalCount);

        return List.copyOf(allItems);
    }

    private MolitAptRentResponse fetchPage(String lawdCd, YearMonth dealYmd, int pageNo) {
        String responseBody = restClient.get()
                .uri(ENDPOINT + "?serviceKey={serviceKey}&LAWD_CD={lawdCd}&DEAL_YMD={dealYmd}"
                                + "&numOfRows={numOfRows}&pageNo={pageNo}",
                        serviceKey, lawdCd, dealYmd.format(DEAL_YMD_FORMAT), PAGE_SIZE, pageNo)
                .retrieve()
                .body(String.class);

        if (responseBody == null || responseBody.isBlank()) {
            throw new MolitAptRentException("MOLIT API가 빈 응답을 반환했습니다");
        }

        try {
            return xmlMapper.readValue(responseBody, MolitAptRentResponse.class);
        } catch (JsonProcessingException e) {
            log.error("MOLIT API XML 파싱 실패. lawdCd={}, dealYmd={}, pageNo={}, responseBody={}",
                    lawdCd, dealYmd, pageNo, responseBody);
            throw new MolitAptRentException("MOLIT API XML 응답을 파싱할 수 없습니다", e);
        }
    }

    /**
     * @return 거래 데이터가 있으면 {@code true}, 정상적인 No Data 응답이면 {@code false}
     */
    private boolean validateResponse(MolitAptRentResponse response, String lawdCd, YearMonth dealYmd) {
        if (response == null || response.header() == null) {
            throw new MolitAptRentException("MOLIT API 응답 구조가 올바르지 않습니다");
        }

        String resultCode = response.header().resultCode();
        if (NO_DATA_CODE.equals(resultCode)) {
            log.debug("MOLIT API 거래 데이터 없음. lawdCd={}, dealYmd={}", lawdCd, dealYmd);
            return false;
        }
        if (!SUCCESS_CODE.equals(resultCode)) {
            throw new MolitAptRentException("MOLIT API 호출 실패: code=%s, message=%s, lawdCd=%s, dealYmd=%s"
                    .formatted(resultCode, response.header().resultMsg(), lawdCd, dealYmd));
        }
        if (response.body() == null) {
            throw new MolitAptRentException("MOLIT API 정상 응답에 body가 없습니다");
        }
        return true;
    }

    private void validateConfiguration() {
        if (serviceKey == null || serviceKey.isBlank()) {
            throw new MolitAptRentException("DATA_GO_KR_SERVICE_KEY가 설정되지 않았습니다");
        }
    }

    public static class MolitAptRentException extends RuntimeException {
        public MolitAptRentException(String message) {
            super(message);
        }

        public MolitAptRentException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
