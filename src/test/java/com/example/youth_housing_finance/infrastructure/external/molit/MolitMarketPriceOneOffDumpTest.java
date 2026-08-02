package com.example.youth_housing_finance.infrastructure.external.molit;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.MarketPriceReference;
import com.example.youth_housing_finance.infrastructure.external.molit.apartment.MolitAptRentClient;
import com.example.youth_housing_finance.infrastructure.external.molit.apartment.dto.MolitAptRentItem;
import com.example.youth_housing_finance.infrastructure.external.molit.detachedhouse.MolitDetachedHouseRentClient;
import com.example.youth_housing_finance.infrastructure.external.molit.detachedhouse.dto.MolitDetachedHouseRentItem;
import com.example.youth_housing_finance.infrastructure.external.molit.officetel.MolitOfficetelRentClient;
import com.example.youth_housing_finance.infrastructure.external.molit.officetel.dto.MolitOfficetelRentItem;
import com.example.youth_housing_finance.infrastructure.external.molit.rowhouse.MolitRowHouseRentClient;
import com.example.youth_housing_finance.infrastructure.external.molit.rowhouse.dto.MolitRowHouseRentItem;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 임시 일회성 스크립트. MOLIT 실거래가 4개 API(아파트/오피스텔/연립다세대/단독다가구)에서
 * 202607(2026년 7월) 데이터만 가져와 DB에 저장하지 않고 로컬 seed JSON 파일로 dump한다.
 * 프론트엔드 개발 중 반복 재기동으로 API 일일 호출 한도(건물유형별 1,000건)를 소진하지
 * 않기 위한 용도. 확인 후 삭제 예정.
 *
 * <p>MOLIT 서버가 가끔 응답 없이 멈추는 경우가 있어, 기본 RestClient(타임아웃 미설정)
 * 대신 connect/read timeout을 짧게 건 별도 RestClient.Builder를 쓴다. 개별 법정동
 * 조회 하나가 실패해도 전체를 중단하지 않고 건너뛴다.</p>
 */
class MolitMarketPriceOneOffDumpTest {

    private static final YearMonth TARGET_MONTH = YearMonth.of(2026, 7);
    private static final Path APARTMENT_OUTPUT_PATH =
            Path.of("src/main/resources/seed/market-price-references-apartment.json");
    private static final Path NON_APARTMENT_OUTPUT_PATH =
            Path.of("src/main/resources/seed/market-price-references-non-apartment.json");

    @Test
    void dumpMarketPriceReferences() throws IOException {
        String serviceKey = System.getenv("DATA_GO_KR_SERVICE_KEY");
        XmlMapper xmlMapper = XmlMapper.builder()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
        MolitRentAggregator aggregator = new MolitRentAggregator();

        // 프론트엔드가 대상주택을 아파트/아파트 이외로만 구분해 입력받기 때문에 파일도 나눈다.
        List<MarketPriceReference> apartment = fetchApartment(serviceKey, xmlMapper, aggregator);
        List<MarketPriceReference> nonApartment = new ArrayList<>();
        nonApartment.addAll(fetchOfficetel(serviceKey, xmlMapper, aggregator));
        nonApartment.addAll(fetchDetachedHouse(serviceKey, xmlMapper, aggregator));
        nonApartment.addAll(fetchRowHouse(serviceKey, xmlMapper, aggregator));

        ObjectMapper outputMapper = new ObjectMapper();
        outputMapper.registerModule(new JavaTimeModule());
        outputMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        outputMapper.writerWithDefaultPrettyPrinter().writeValue(APARTMENT_OUTPUT_PATH.toFile(), apartment);
        outputMapper.writerWithDefaultPrettyPrinter().writeValue(NON_APARTMENT_OUTPUT_PATH.toFile(), nonApartment);

        System.out.println("저장 완료: " + APARTMENT_OUTPUT_PATH.toAbsolutePath() + " (" + apartment.size() + "건)");
        System.out.println("저장 완료: " + NON_APARTMENT_OUTPUT_PATH.toAbsolutePath() + " (" + nonApartment.size() + "건)");
    }

    private static RestClient.Builder timeoutBuilder() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(10_000);
        return RestClient.builder().requestFactory(factory);
    }

    private List<MarketPriceReference> fetchApartment(
            String serviceKey, XmlMapper xmlMapper, MolitRentAggregator aggregator) {
        MolitAptRentClient client = new MolitAptRentClient(timeoutBuilder(), xmlMapper, serviceKey);
        Map<LawdCode, List<MolitAptRentItem>> itemsByLawdCode = new EnumMap<>(LawdCode.class);
        int total = LawdCode.values().length;
        int progress = 0;
        for (LawdCode lawdCode : LawdCode.values()) {
            itemsByLawdCode.put(lawdCode, fetchSafely("아파트", lawdCode, () -> client.fetchAll(lawdCode.code(), TARGET_MONTH)));
            progress++;
            if (progress % 20 == 0) {
                System.out.println("[아파트] " + progress + "/" + total);
            }
        }
        System.out.println("[아파트] 수집 완료");
        return aggregator.aggregate(itemsByLawdCode, TARGET_MONTH, BuildingType.APARTMENT);
    }

    private List<MarketPriceReference> fetchOfficetel(
            String serviceKey, XmlMapper xmlMapper, MolitRentAggregator aggregator) {
        MolitOfficetelRentClient client = new MolitOfficetelRentClient(timeoutBuilder(), xmlMapper, serviceKey);
        Map<LawdCode, List<MolitOfficetelRentItem>> itemsByLawdCode = new EnumMap<>(LawdCode.class);
        int total = LawdCode.values().length;
        int progress = 0;
        for (LawdCode lawdCode : LawdCode.values()) {
            itemsByLawdCode.put(lawdCode, fetchSafely("오피스텔", lawdCode, () -> client.fetchAll(lawdCode.code(), TARGET_MONTH)));
            progress++;
            if (progress % 20 == 0) {
                System.out.println("[오피스텔] " + progress + "/" + total);
            }
        }
        System.out.println("[오피스텔] 수집 완료");
        return aggregator.aggregate(itemsByLawdCode, TARGET_MONTH, BuildingType.OFFICETEL);
    }

    private List<MarketPriceReference> fetchDetachedHouse(
            String serviceKey, XmlMapper xmlMapper, MolitRentAggregator aggregator) {
        MolitDetachedHouseRentClient client =
                new MolitDetachedHouseRentClient(timeoutBuilder(), xmlMapper, serviceKey);
        Map<LawdCode, List<MolitDetachedHouseRentItem>> itemsByLawdCode = new EnumMap<>(LawdCode.class);
        int total = LawdCode.values().length;
        int progress = 0;
        for (LawdCode lawdCode : LawdCode.values()) {
            itemsByLawdCode.put(lawdCode, fetchSafely("단독다가구", lawdCode, () -> client.fetchAll(lawdCode.code(), TARGET_MONTH)));
            progress++;
            if (progress % 20 == 0) {
                System.out.println("[단독다가구] " + progress + "/" + total);
            }
        }
        System.out.println("[단독다가구] 수집 완료");
        return aggregator.aggregate(itemsByLawdCode, TARGET_MONTH, BuildingType.DETACHED_HOUSE);
    }

    private List<MarketPriceReference> fetchRowHouse(
            String serviceKey, XmlMapper xmlMapper, MolitRentAggregator aggregator) {
        MolitRowHouseRentClient client = new MolitRowHouseRentClient(timeoutBuilder(), xmlMapper, serviceKey);
        Map<LawdCode, List<MolitRowHouseRentItem>> itemsByLawdCode = new EnumMap<>(LawdCode.class);
        int total = LawdCode.values().length;
        int progress = 0;
        for (LawdCode lawdCode : LawdCode.values()) {
            itemsByLawdCode.put(lawdCode, fetchSafely("연립다세대", lawdCode, () -> client.fetchAll(lawdCode.code(), TARGET_MONTH)));
            progress++;
            if (progress % 20 == 0) {
                System.out.println("[연립다세대] " + progress + "/" + total);
            }
        }
        System.out.println("[연립다세대] 수집 완료");
        return aggregator.aggregate(itemsByLawdCode, TARGET_MONTH, BuildingType.ROW_HOUSE);
    }

    private <T> List<T> fetchSafely(String label, LawdCode lawdCode, java.util.function.Supplier<List<T>> fetch) {
        try {
            return fetch.get();
        } catch (Exception e) {
            System.out.println("[" + label + "] " + lawdCode.districtName() + "(" + lawdCode.code()
                    + ") 조회 실패, 건너뜁니다: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            return List.of();
        }
    }
}
