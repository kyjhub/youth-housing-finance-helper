package com.example.youth_housing_finance.domain.service;

import com.example.youth_housing_finance.domain.model.RentLoanOption;
import com.example.youth_housing_finance.domain.model.RentLoanRecommendation;
import com.example.youth_housing_finance.domain.model.UserProfile;
import com.example.youth_housing_finance.domain.rule.PolicyEligibilityRegistry;
import com.example.youth_housing_finance.infrastructure.external.finlife.FinlifeLoanOptionEntity;
import com.example.youth_housing_finance.infrastructure.external.finlife.FinlifeLoanOptionJpaRepository;
import com.example.youth_housing_finance.infrastructure.external.finlife.FinlifeLoanProductEntity;
import com.example.youth_housing_finance.infrastructure.external.finlife.FinlifeLoanProductJpaRepository;
import com.example.youth_housing_finance.infrastructure.external.finlife.FinlifeRentLoanAdapter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FinlifeLoanRecommendationService {

    private final FinlifeLoanProductJpaRepository productRepository;
    private final FinlifeLoanOptionJpaRepository optionRepository;
    private final PolicyEligibilityRegistry eligibilityRegistry;

    public List<RentLoanRecommendation> recommend(UserProfile profile) {
        List<FinlifeLoanProductEntity> eligibleProducts = productRepository.findAll().stream()
                .filter(entity -> eligibilityRegistry.isEligible(
                        FinlifeRentLoanAdapter.SOURCE_NAME, entity.getProgramId(), profile))
                .toList();
        if (eligibleProducts.isEmpty()) {
            return List.of();
        }

        List<String> productIds = eligibleProducts.stream()
                .map(FinlifeLoanProductEntity::getProgramId)
                .toList();
        Map<String, List<FinlifeLoanOptionEntity>> optionsByProductId =
                optionRepository.findAllByProduct_ProgramIdIn(productIds).stream()
                        .collect(Collectors.groupingBy(
                                option -> option.getProduct().getProgramId(),
                                LinkedHashMap::new,
                                Collectors.toList()
                        ));

        return eligibleProducts.stream()
                .map(product -> toRecommendation(
                        product,
                        optionsByProductId.getOrDefault(product.getProgramId(), List.of())))
                .toList();
    }

    private RentLoanRecommendation toRecommendation(
            FinlifeLoanProductEntity product,
            List<FinlifeLoanOptionEntity> options) {
        return new RentLoanRecommendation(
                product.getProgramId(),
                product.getKorCoNm(),
                product.getFinPrdtNm(),
                product.getJoinWay(),
                product.getLoanLmt(),
                product.getLoanInciExpn(),
                product.getErlyRpayFee(),
                product.getDlyRate(),
                product.getEligibilityExtractedText(),
                options.stream().map(this::toOption).toList()
        );
    }

    private RentLoanOption toOption(FinlifeLoanOptionEntity option) {
        return new RentLoanOption(
                option.getRpayTypeNm(),
                option.getLendRateTypeNm(),
                option.getLendRateMin(),
                option.getLendRateMax(),
                option.getLendRateAvg()
        );
    }
}
