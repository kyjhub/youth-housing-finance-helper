package com.example.youth_housing_finance.application.markettransaction;

import com.example.youth_housing_finance.domain.loan.model.LegalDongCode;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.example.youth_housing_finance.domain.loan.model.TargetHouseType;
import com.example.youth_housing_finance.domain.model.BuildingType;
import com.example.youth_housing_finance.domain.model.HousingType;
import com.example.youth_housing_finance.domain.model.LawdCode;
import com.example.youth_housing_finance.domain.model.MolitTransaction;
import com.example.youth_housing_finance.infrastructure.persistence.molit.MolitTransactionEntity;
import com.example.youth_housing_finance.infrastructure.persistence.molit.MolitTransactionJpaRepository;
import com.example.youth_housing_finance.infrastructure.persistence.molit.MolitTransactionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 사용자가 입력한 대상주택 조건(지역+건물유형+임차방식+전용면적)과 전용면적이 가장 가까운
 * MOLIT 실거래 1건을 찾는다. 지역 단위 중앙값 대신 실제 거래 1건을 그대로 보여주는 방식이라,
 * "예측"이나 "추정"을 하지 않고 근거 있는 실거래 사례만 제공한다. 정확히 같은 시군구에
 * 없으면 더 넓은 지역그룹으로 한 번만 완화해서 재조회한다(그래도 없으면 결과 없음).
 */
@Service
@RequiredArgsConstructor
public class NearestMolitTransactionService {

    private static final Map<String, LawdCode> LAWD_CODE_BY_CODE = Arrays.stream(LawdCode.values())
            .collect(Collectors.toUnmodifiableMap(LawdCode::code, Function.identity()));

    private final MolitTransactionJpaRepository repository;

    public Optional<MolitTransaction> findNearest(
            TargetHouseType targetHouseType,
            LegalDongCode desiredRegion,
            LoanHousingType housingType,
            BigDecimal exclusiveArea
    ) {
        if (targetHouseType == null || targetHouseType == TargetHouseType.UNKNOWN
                || desiredRegion == null || housingType == null || exclusiveArea == null) {
            return Optional.empty();
        }

        List<BuildingType> buildingTypes = toBuildingTypes(targetHouseType);
        HousingType molitHousingType = toHousingType(housingType);
        String lawdCd = desiredRegion.code().substring(0, 5);

        List<MolitTransactionEntity> exact = repository.findNearestByLawdCd(
                buildingTypes, lawdCd, molitHousingType, exclusiveArea);
        if (!exact.isEmpty()) {
            return Optional.of(MolitTransactionMapper.toDomain(exact.get(0)));
        }

        LawdCode lawdCode = LAWD_CODE_BY_CODE.get(lawdCd);
        if (lawdCode == null) {
            return Optional.empty();
        }
        List<MolitTransactionEntity> broader = repository.findNearestByRegion(
                buildingTypes, lawdCode.regionGroup(), molitHousingType, exclusiveArea);
        return broader.isEmpty()
                ? Optional.empty()
                : Optional.of(MolitTransactionMapper.toDomain(broader.get(0)));
    }

    private List<BuildingType> toBuildingTypes(TargetHouseType targetHouseType) {
        return switch (targetHouseType) {
            case APARTMENT -> List.of(BuildingType.APARTMENT);
            case OTHER -> List.of(BuildingType.OFFICETEL, BuildingType.DETACHED_HOUSE, BuildingType.ROW_HOUSE);
            case UNKNOWN -> List.of();
        };
    }

    private HousingType toHousingType(LoanHousingType housingType) {
        return housingType == LoanHousingType.JEONSE ? HousingType.JEONSE : HousingType.WOLSE;
    }
}
