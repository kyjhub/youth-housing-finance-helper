package com.example.youth_housing_finance.infrastructure.persistence.loan;

import com.example.youth_housing_finance.infrastructure.external.molit.LawdCode;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Converter
public class LawdCodeConverter implements AttributeConverter<LawdCode, String> {

    private static final Map<String, LawdCode> BY_CODE = Arrays.stream(LawdCode.values())
            .collect(Collectors.toUnmodifiableMap(LawdCode::code, Function.identity()));

    @Override
    public String convertToDatabaseColumn(LawdCode attribute) {
        return attribute == null ? null : attribute.code();
    }

    @Override
    public LawdCode convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        LawdCode lawdCode = BY_CODE.get(dbData);
        if (lawdCode == null) {
            throw new IllegalArgumentException("지원하지 않는 법정동코드입니다: " + dbData);
        }
        return lawdCode;
    }
}
