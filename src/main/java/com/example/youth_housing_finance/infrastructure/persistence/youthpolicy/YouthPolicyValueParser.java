package com.example.youth_housing_finance.infrastructure.persistence.youthpolicy;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.stream.Collectors;

@Slf4j
public final class YouthPolicyValueParser {

    private YouthPolicyValueParser() {
    }

    public static Integer parseInteger(String value, String policyNumber, String fieldName) {
        if (!hasText(value)) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            log.warn("온통청년 숫자 필드 무시. plcyNo={}, field={}, value={}", policyNumber, fieldName, value);
            return null;
        }
    }

    public static BigDecimal parseDecimal(String value, String policyNumber, String fieldName) {
        if (!hasText(value)) {
            return null;
        }
        try {
            return new BigDecimal(value.replace(",", "").trim());
        } catch (NumberFormatException e) {
            log.warn("온통청년 숫자 필드 무시. plcyNo={}, field={}, value={}", policyNumber, fieldName, value);
            return null;
        }
    }

    public static String joinNonBlank(String... values) {
        return Arrays.stream(values)
                .filter(YouthPolicyValueParser::hasText)
                .map(String::trim)
                .collect(Collectors.joining("\n"));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
