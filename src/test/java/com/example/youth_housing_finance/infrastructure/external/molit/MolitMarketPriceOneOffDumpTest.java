package com.example.youth_housing_finance.infrastructure.external.molit;

import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.example.youth_housing_finance.domain.model.LawdCode;
import com.example.youth_housing_finance.infrastructure.external.molit.apartment.MolitAptRentClient;
import com.example.youth_housing_finance.infrastructure.external.molit.apartment.dto.MolitAptRentItem;
import com.example.youth_housing_finance.infrastructure.external.molit.detachedhouse.MolitDetachedHouseRentClient;
import com.example.youth_housing_finance.infrastructure.external.molit.detachedhouse.dto.MolitDetachedHouseRentItem;
import com.example.youth_housing_finance.infrastructure.external.molit.officetel.MolitOfficetelRentClient;
import com.example.youth_housing_finance.infrastructure.external.molit.officetel.dto.MolitOfficetelRentItem;
import com.example.youth_housing_finance.infrastructure.external.molit.rowhouse.MolitRowHouseRentClient;
import com.example.youth_housing_finance.infrastructure.external.molit.rowhouse.dto.MolitRowHouseRentItem;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * 임시 일회성 스크립트. MOLIT 실거래가 4개 API(아파트/오피스텔/연립다세대/단독다가구)에서
 * 202607(2026년 7월) 데이터를 가져와 DB에 저장하지 않고 로컬 seed JSON 파일로 dump한다.
 * 중앙값으로 집계하지 않고 개별 거래를 원본 그대로(전용면적 포함) 남겨서, 사용자 대상주택
 * 조건과 가장 가까운 실거래 1건을 조회하는 데 쓴다. 확인 후 삭제 예정.
 *
 * <p>MOLIT 서버가 가끔 응답 없이 멈추는 경우가 있어, 기본 RestClient(타임아웃 미설정)
 * 대신 connect/read timeout을 짧게 건 별도 RestClient.Builder를 쓴다. 개별 법정동
 * 조회 하나가 실패해도 전체를 중단하지 않고 건너뛴다.</p>
 *
 * <p>{@code ./gradlew test}에 포함되면 실행 때마다 실제 MOLIT API를 다시 호출해서
 * seed 파일을 덮어쓰게 되어(레이트리밋에 걸리면 빈 파일로 덮어써질 위험) {@code @Disabled}
 * 처리한다. seed를 다시 만들어야 할 때만 애너테이션을 잠시 지우고 실행할 것.</p>
 */
@Disabled("실제 MOLIT API를 호출해 seed 파일을 덮어쓰는 수동 스크립트. 재수집이 필요할 때만 애너테이션을 지우고 실행할 것.")
class MolitMarketPriceOneOffDumpTest {

    private static final YearMonth TARGET_MONTH = YearMonth.of(2026, 7);
    private static final BigDecimal TEN_THOUSAND = new BigDecimal("10000");
    private static final Path APARTMENT_OUTPUT_PATH =
            Path.of("src/main/resources/seed/molit-transactions-apartment.json");
    private static final Path NON_APARTMENT_OUTPUT_PATH =
            Path.of("src/main/resources/seed/molit-transactions-non-apartment.json");

    @Test
    void dumpMolitTransactions() throws IOException {
        String serviceKey = System.getenv("DATA_GO_KR_SERVICE_KEY");
        XmlMapper xmlMapper = XmlMapper.builder()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
        ObjectMapper rawItemMapper = new ObjectMapper();

        List<SeedTransaction> apartment = fetchApartment(serviceKey, xmlMapper, rawItemMapper);
        List<SeedTransaction> nonApartment = new ArrayList<>();
        nonApartment.addAll(fetchOfficetel(serviceKey, xmlMapper, rawItemMapper));
        nonApartment.addAll(fetchDetachedHouse(serviceKey, xmlMapper, rawItemMapper));
        nonApartment.addAll(fetchRowHouse(serviceKey, xmlMapper, rawItemMapper));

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

    private List<SeedTransaction> fetchApartment(String serviceKey, XmlMapper xmlMapper, ObjectMapper rawItemMapper) {
        MolitAptRentClient client = new MolitAptRentClient(timeoutBuilder(), xmlMapper, serviceKey);
        List<SeedTransaction> transactions = new ArrayList<>();
        int total = LawdCode.values().length;
        int progress = 0;
        for (LawdCode lawdCode : LawdCode.values()) {
            for (MolitAptRentItem item : fetchSafely("아파트", lawdCode,
                    () -> client.fetchAll(lawdCode.code(), TARGET_MONTH))) {
                transactions.add(toTransaction(
                        BuildingType.APARTMENT, lawdCode, item.excluUseAr(),
                        item.deposit(), item.monthlyRent(), item.dealYear(), item.dealMonth(),
                        rawItemMapper.valueToTree(item)));
            }
            progress++;
            if (progress % 20 == 0) {
                System.out.println("[아파트] " + progress + "/" + total);
            }
        }
        System.out.println("[아파트] 수집 완료");
        return transactions;
    }

    private List<SeedTransaction> fetchOfficetel(String serviceKey, XmlMapper xmlMapper, ObjectMapper rawItemMapper) {
        MolitOfficetelRentClient client = new MolitOfficetelRentClient(timeoutBuilder(), xmlMapper, serviceKey);
        List<SeedTransaction> transactions = new ArrayList<>();
        int total = LawdCode.values().length;
        int progress = 0;
        for (LawdCode lawdCode : LawdCode.values()) {
            for (MolitOfficetelRentItem item : fetchSafely("오피스텔", lawdCode,
                    () -> client.fetchAll(lawdCode.code(), TARGET_MONTH))) {
                transactions.add(toTransaction(
                        BuildingType.OFFICETEL, lawdCode, item.excluUseAr(),
                        item.deposit(), item.monthlyRent(), item.dealYear(), item.dealMonth(),
                        rawItemMapper.valueToTree(item)));
            }
            progress++;
            if (progress % 20 == 0) {
                System.out.println("[오피스텔] " + progress + "/" + total);
            }
        }
        System.out.println("[오피스텔] 수집 완료");
        return transactions;
    }

    private List<SeedTransaction> fetchDetachedHouse(
            String serviceKey, XmlMapper xmlMapper, ObjectMapper rawItemMapper) {
        MolitDetachedHouseRentClient client =
                new MolitDetachedHouseRentClient(timeoutBuilder(), xmlMapper, serviceKey);
        List<SeedTransaction> transactions = new ArrayList<>();
        int total = LawdCode.values().length;
        int progress = 0;
        for (LawdCode lawdCode : LawdCode.values()) {
            for (MolitDetachedHouseRentItem item : fetchSafely("단독다가구", lawdCode,
                    () -> client.fetchAll(lawdCode.code(), TARGET_MONTH))) {
                // 단독·다가구는 전용면적(excluUseAr) 필드가 없어 연면적(totalFloorAr)으로 대체한다.
                transactions.add(toTransaction(
                        BuildingType.DETACHED_HOUSE, lawdCode, item.totalFloorAr(),
                        item.deposit(), item.monthlyRent(), item.dealYear(), item.dealMonth(),
                        rawItemMapper.valueToTree(item)));
            }
            progress++;
            if (progress % 20 == 0) {
                System.out.println("[단독다가구] " + progress + "/" + total);
            }
        }
        System.out.println("[단독다가구] 수집 완료");
        return transactions;
    }

    private List<SeedTransaction> fetchRowHouse(String serviceKey, XmlMapper xmlMapper, ObjectMapper rawItemMapper) {
        MolitRowHouseRentClient client = new MolitRowHouseRentClient(timeoutBuilder(), xmlMapper, serviceKey);
        List<SeedTransaction> transactions = new ArrayList<>();
        int total = LawdCode.values().length;
        int progress = 0;
        for (LawdCode lawdCode : LawdCode.values()) {
            for (MolitRowHouseRentItem item : fetchSafely("연립다세대", lawdCode,
                    () -> client.fetchAll(lawdCode.code(), TARGET_MONTH))) {
                transactions.add(toTransaction(
                        BuildingType.ROW_HOUSE, lawdCode, item.excluUseAr(),
                        item.deposit(), item.monthlyRent(), item.dealYear(), item.dealMonth(),
                        rawItemMapper.valueToTree(item)));
            }
            progress++;
            if (progress % 20 == 0) {
                System.out.println("[연립다세대] " + progress + "/" + total);
            }
        }
        System.out.println("[연립다세대] 수집 완료");
        return transactions;
    }

    private SeedTransaction toTransaction(
            BuildingType buildingType, LawdCode lawdCode, String areaText,
            String depositText, String monthlyRentText, String dealYear, String dealMonth,
            JsonNode rawItem
    ) {
        BigDecimal deposit = parseAmount(depositText).multiply(TEN_THOUSAND);
        BigDecimal monthlyRent = parseAmount(monthlyRentText).multiply(TEN_THOUSAND);
        HousingType housingType = monthlyRent.signum() == 0 ? HousingType.JEONSE : HousingType.WOLSE;
        BigDecimal exclusiveArea = parseArea(areaText);
        String dealYearMonth = dealYear + "-" + (dealMonth.length() == 1 ? "0" + dealMonth : dealMonth);

        return new SeedTransaction(
                buildingType,
                lawdCode.code(),
                lawdCode.regionGroup(),
                housingType,
                dealYearMonth,
                deposit,
                monthlyRent,
                exclusiveArea,
                rawItem);
    }

    private BigDecimal parseAmount(String value) {
        if (value == null || value.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(value.replace(",", "").trim());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private BigDecimal parseArea(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value.replace(",", "").trim());
        } catch (NumberFormatException e) {
            return null;
        }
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

    private record SeedTransaction(
            BuildingType buildingType,
            String lawdCd,
            String region,
            HousingType housingType,
            String dealYearMonth,
            BigDecimal deposit,
            BigDecimal monthlyRent,
            BigDecimal exclusiveArea,
            JsonNode rawItem
    ) {
    }
}
