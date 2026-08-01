package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.domain.loan.model.RegulationType;
import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Order(2)
@RequiredArgsConstructor
public class RegulatedAreaSeedInitializer implements ApplicationRunner {

    private static final String SEED_PATH = "seed/regulated-areas.json";
    private static final Map<String, LawdCode> LAWD_CODE_BY_CODE =
            Arrays.stream(LawdCode.values())
                    .collect(Collectors.toUnmodifiableMap(
                            LawdCode::code,
                            Function.identity()));

    @Qualifier("externalDataObjectMapper")
    private final ObjectMapper objectMapper;
    private final RegulatedAreaJpaRepository repository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }

        try (InputStream input =
                     new ClassPathResource(SEED_PATH).getInputStream()) {
            List<SeedGroup> groups = objectMapper.readValue(
                    input,
                    new TypeReference<List<SeedGroup>>() {
                    });

            Map<String, RegulatedAreaEntity> uniqueAreas =
                    new LinkedHashMap<>();
            for (SeedGroup group : groups) {
                for (RegulationType type : group.regulationTypes()) {
                    for (String code : group.lawdCodes()) {
                        String key = type.name() + ":" + code;
                        uniqueAreas.putIfAbsent(
                                key,
                                toEntity(type, code));
                    }
                }
            }

            repository.saveAll(uniqueAreas.values());
        } catch (IOException e) {
            throw new IllegalStateException(
                    "규제지역 Seed를 읽을 수 없습니다: " + SEED_PATH,
                    e);
        }
    }

    private RegulatedAreaEntity toEntity(
            RegulationType regulationType,
            String code
    ) {
        LawdCode lawdCode = LAWD_CODE_BY_CODE.get(code);
        if (lawdCode == null) {
            throw new IllegalStateException(
                    "규제지역 Seed에 지원하지 않는 법정동코드가 있습니다: "
                            + code);
        }

        return RegulatedAreaEntity.builder()
                .regulationType(regulationType)
                .lawdCode(lawdCode)
                .build();
    }

    private record SeedGroup(
            String description,
            List<RegulationType> regulationTypes,
            List<String> lawdCodes
    ) {
    }
}
