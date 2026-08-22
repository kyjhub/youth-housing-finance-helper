package com.example.youth_housing_finance.infrastructure.external.finlife;

import com.example.youth_housing_finance.domain.port.ExternalDataSyncPort;
import com.example.youth_housing_finance.domain.port.SyncResult;
import com.example.youth_housing_finance.infrastructure.external.finlife.dto.FinlifeLoanBaseItem;
import com.example.youth_housing_finance.infrastructure.external.finlife.dto.FinlifeLoanOptionItem;
import com.example.youth_housing_finance.infrastructure.external.finlife.dto.FinlifeRentLoanResponse;
import com.example.youth_housing_finance.infrastructure.persistence.finlife.FinlifeLoanProductEntity;
import com.example.youth_housing_finance.infrastructure.persistence.finlife.FinlifeLoanProductJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.finlife.FinlifeLoanProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class FinlifeRentLoanAdapter implements ExternalDataSyncPort {

    private static final List<String> TOP_FINANCIAL_GROUP_NUMBERS =
            List.of("020000", "030200", "030300", "050000", "060000");
    public static final String SOURCE_NAME = "finlife-rent-loan";

    private static final Comparator<FinlifeLoanBaseItem> LATEST_DISCLOSURE =
            Comparator.comparing((FinlifeLoanBaseItem item) -> isBlank(item.dcls_end_day()))
                    .thenComparing(item -> nullToEmpty(item.dcls_month()));

    private final FinlifeRentLoanClient client;
    private final FinlifeLoanProductJpaRepository repository;

    @Override
    @Transactional
    public SyncResult sync() {
        FetchedItems fetchedItems = fetchAllPages();
        Map<ProductKey, FinlifeLoanBaseItem> latestProducts = selectLatestProducts(fetchedItems.baseItems());
        Map<DisclosureKey, List<FinlifeLoanOptionItem>> optionsByDisclosure =
                fetchedItems.optionItems().stream()
                        .collect(Collectors.groupingBy(
                                DisclosureKey::from,
                                LinkedHashMap::new,
                                Collectors.toList()));

        List<MappedProduct> mappedProducts = latestProducts.values().stream()
                .map(item -> new MappedProduct(
                        item,
                        optionsByDisclosure.getOrDefault(DisclosureKey.from(item), List.of())))
                .toList();

        persistDetails(mappedProducts);
        return SyncResult.of(mappedProducts.size());
    }

    @Override
    public String sourceName() {
        return SOURCE_NAME;
    }

    private FetchedItems fetchAllPages() {
        List<FinlifeLoanBaseItem> baseItems = new ArrayList<>();
        List<FinlifeLoanOptionItem> optionItems = new ArrayList<>();

        for (String topFinGrpNo : TOP_FINANCIAL_GROUP_NUMBERS) {
            int pageNumber = 1;
            int maxPageNumber;

            do {
                FinlifeRentLoanResponse.Result result = client.search(topFinGrpNo, pageNumber).result();
                baseItems.addAll(orEmpty(result.baseList()));
                optionItems.addAll(orEmpty(result.optionList()));

                maxPageNumber = parsePageNumber(
                        result.max_page_no(), "max_page_no", topFinGrpNo, 0);
                int currentPageNumber = parsePageNumber(
                        result.now_page_no(), "now_page_no", topFinGrpNo, 0);
                if (maxPageNumber > 0 && currentPageNumber < pageNumber) {
                    throw new IllegalStateException(
                            "Finlife 페이지 번호가 요청보다 작습니다: group=%s, requested=%d, actual=%d"
                                    .formatted(topFinGrpNo, pageNumber, currentPageNumber));
                }
                pageNumber = currentPageNumber + 1;
            } while (pageNumber <= maxPageNumber);
        }

        return new FetchedItems(List.copyOf(baseItems), List.copyOf(optionItems));
    }

    private Map<ProductKey, FinlifeLoanBaseItem> selectLatestProducts(List<FinlifeLoanBaseItem> items) {
        return items.stream()
                .filter(this::hasProductKey)
                .collect(Collectors.toMap(
                        ProductKey::from,
                        Function.identity(),
                        (first, second) -> LATEST_DISCLOSURE.compare(first, second) >= 0 ? first : second,
                        LinkedHashMap::new
                ));
    }

    private boolean hasProductKey(FinlifeLoanBaseItem item) {
        if (item != null && !isBlank(item.fin_co_no()) && !isBlank(item.fin_prdt_cd())) {
            return true;
        }
        log.warn("Finlife 상품 식별자가 비어 있어 제외합니다. item={}", item);
        return false;
    }

    private void persistDetails(List<MappedProduct> products) {
        for (MappedProduct product : products) {
            FinlifeLoanBaseItem baseItem = product.baseItem();
            String programId = "finlife-" + baseItem.fin_co_no() + "-" + baseItem.fin_prdt_cd();
            FinlifeLoanProductEntity entity = repository.findById(programId)
                    .orElseGet(() -> FinlifeLoanProductMapper.newEntity(programId));

            FinlifeLoanProductMapper.updateBaseFields(entity, baseItem);

            // 기존 옵션 삭제를 먼저 flush로 확정한 뒤에 새 옵션을 추가한다 — 그러지 않으면
            // 조합(program_id, rpay_type, lend_rate_type)이 그대로인 상품을 재동기화할 때
            // 삭제 전에 같은 조합의 새 행을 추가하려다 unique 제약을 위반할 수 있다.
            entity.getOptions().clear();
            repository.saveAndFlush(entity);

            product.options().stream()
                    .filter(java.util.Objects::nonNull)
                    .map(option -> FinlifeLoanProductMapper.toOptionEntity(entity, option))
                    .forEach(entity.getOptions()::add);
            repository.save(entity);
        }
    }

    private int parsePageNumber(String value, String fieldName, String topFinGrpNo, int minimum) {
        try {
            int pageNumber = Integer.parseInt(value);
            if (pageNumber < minimum) {
                throw new NumberFormatException("최솟값보다 작음");
            }
            return pageNumber;
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "Finlife 페이지 정보가 올바르지 않습니다: group=%s, field=%s, value=%s"
                            .formatted(topFinGrpNo, fieldName, value),
                    e);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static <T> List<T> orEmpty(List<T> values) {
        return values == null ? List.of() : values;
    }

    private record ProductKey(String financialCompanyNumber, String financialProductCode) {
        private static ProductKey from(FinlifeLoanBaseItem item) {
            return new ProductKey(item.fin_co_no(), item.fin_prdt_cd());
        }
    }

    private record DisclosureKey(
            String disclosureMonth,
            String financialCompanyNumber,
            String financialProductCode) {
        private static DisclosureKey from(FinlifeLoanBaseItem item) {
            return new DisclosureKey(item.dcls_month(), item.fin_co_no(), item.fin_prdt_cd());
        }

        private static DisclosureKey from(FinlifeLoanOptionItem item) {
            return new DisclosureKey(item.dcls_month(), item.fin_co_no(), item.fin_prdt_cd());
        }
    }

    private record FetchedItems(
            List<FinlifeLoanBaseItem> baseItems,
            List<FinlifeLoanOptionItem> optionItems) {
    }

    private record MappedProduct(
            FinlifeLoanBaseItem baseItem,
            List<FinlifeLoanOptionItem> options) {
    }
}
