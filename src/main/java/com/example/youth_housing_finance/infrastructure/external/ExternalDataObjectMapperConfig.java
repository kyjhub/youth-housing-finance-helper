package com.example.youth_housing_finance.infrastructure.external;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

/**
 * jackson-dataformat-xml(XML 파싱용)은 Jackson 2 계열이라 XmlMapper가 ObjectMapper의
 * 하위 타입이 된다. 외부 데이터 파싱 전용 매퍼를 별도 빈으로 노출하면서도, 컨트롤러가 쓰는
 * 웹 JSON 직렬화가 Boot 기본 커스터마이징(JavaTimeModule 등)을 그대로 받도록 primary
 * ObjectMapper를 Jackson2ObjectMapperBuilder로 명시적으로 재현해 분리한다.
 */
@Configuration
public class ExternalDataObjectMapperConfig {

    @Bean
    @Primary
    public ObjectMapper objectMapper(Jackson2ObjectMapperBuilder builder) {
        return builder.build();
    }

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
