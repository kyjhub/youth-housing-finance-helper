package com.example.youth_housing_finance.infrastructure.external.molit;

import com.example.youth_housing_finance.infrastructure.external.molit.dto.MolitRentResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.client.RestClient;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class MolitRentClient<T> {

    private static final String SUCCESS_CODE = "000";
    private static final String NO_DATA_CODE = "03";
    private static final int PAGE_SIZE = 100;
    private static final DateTimeFormatter DEAL_YMD_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");

    private final RestClient restClient;
    private final XmlMapper xmlMapper;
    private final String serviceKey;
    private final String endpoint;
    private final JavaType responseType;

    public MolitRentClient(RestClient restClient, XmlMapper xmlMapper, String serviceKey,
                           String endpoint, Class<T> itemType) {
        this.restClient = restClient;
        this.xmlMapper = xmlMapper;
        this.serviceKey = serviceKey;
        this.endpoint = endpoint;
        this.responseType = xmlMapper.getTypeFactory().constructParametricType(MolitRentResponse.class, itemType);
    }

    public List<T> fetchAll(String lawdCd, YearMonth dealYmd) {
        validateConfiguration();

        List<T> allItems = new ArrayList<>();
        int pageNo = 1;
        int totalCount;
        do {
            MolitRentResponse<T> response = fetchPage(lawdCd, dealYmd, pageNo);
            if (!validateResponse(response, lawdCd, dealYmd)) {
                return List.copyOf(allItems);
            }

            MolitRentResponse.Body<T> body = response.body();
            if (body.items() != null && body.items().item() != null) {
                allItems.addAll(body.items().item());
            }
            totalCount = body.totalCount();
            pageNo++;
        } while ((long) (pageNo - 1) * PAGE_SIZE < totalCount);

        return List.copyOf(allItems);
    }

    private MolitRentResponse<T> fetchPage(String lawdCd, YearMonth dealYmd, int pageNo) {
        String responseBody = restClient.get()
                .uri(endpoint + "?serviceKey={serviceKey}&LAWD_CD={lawdCd}&DEAL_YMD={dealYmd}"
                                + "&numOfRows={numOfRows}&pageNo={pageNo}",
                        serviceKey, lawdCd, dealYmd.format(DEAL_YMD_FORMAT), PAGE_SIZE, pageNo)
                .retrieve()
                .body(String.class);

        if (responseBody == null || responseBody.isBlank()) {
            throw new MolitRentException("MOLIT API가 빈 응답을 반환했습니다");
        }

        try {
            return xmlMapper.readValue(responseBody, responseType);
        } catch (JsonProcessingException e) {
            log.error("MOLIT API XML 파싱 실패. lawdCd={}, dealYmd={}, pageNo={}, responseBody={}",
                    lawdCd, dealYmd, pageNo, responseBody);
            throw new MolitRentException("MOLIT API XML 응답을 파싱할 수 없습니다", e);
        }
    }

    private boolean validateResponse(MolitRentResponse<T> response, String lawdCd, YearMonth dealYmd) {
        if (response == null || response.header() == null) {
            throw new MolitRentException("MOLIT API 응답 구조가 올바르지 않습니다");
        }

        String resultCode = response.header().resultCode();
        if (NO_DATA_CODE.equals(resultCode)) {
            log.debug("MOLIT API 거래 데이터 없음. lawdCd={}, dealYmd={}", lawdCd, dealYmd);
            return false;
        }
        if (!SUCCESS_CODE.equals(resultCode)) {
            throw new MolitRentException("MOLIT API 호출 실패: code=%s, message=%s, lawdCd=%s, dealYmd=%s"
                    .formatted(resultCode, response.header().resultMsg(), lawdCd, dealYmd));
        }
        if (response.body() == null) {
            throw new MolitRentException("MOLIT API 정상 응답에 body가 없습니다");
        }
        return true;
    }

    private void validateConfiguration() {
        if (serviceKey == null || serviceKey.isBlank()) {
            throw new MolitRentException("DATA_GO_KR_SERVICE_KEY가 설정되지 않았습니다");
        }
    }
}
