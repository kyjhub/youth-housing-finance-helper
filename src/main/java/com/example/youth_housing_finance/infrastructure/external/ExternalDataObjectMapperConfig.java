package com.example.youth_housing_finance.infrastructure.external;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring Boot 4.1의 기본 JSON 스택은 Jackson 3(tools.jackson)이지만, XML 파싱이 필요한
 * 외부 데이터소스 어댑터(예: 온통청년 XML API)가 쓰는 jackson-dataformat-xml은 Jackson 2
 * (com.fasterxml.jackson) 계열이라 타입이 다르다. 웹 계층 JSON 직렬화와는 별개로,
 * 외부 데이터 파싱 전용 ObjectMapper를 이 설정에서만 명시적으로 제공한다.
 */
@Configuration
public class ExternalDataObjectMapperConfig {

    @Bean
    public ObjectMapper externalDataObjectMapper() {
        return new ObjectMapper();
    }

    @Bean
    public XmlMapper externalXmlMapper() {
        return XmlMapper.builder()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
    }
}
