package com.example.youth_housing_finance.infrastructure.external.molit.apartment;

import com.example.youth_housing_finance.infrastructure.external.molit.MolitRentClient;
import com.example.youth_housing_finance.infrastructure.external.molit.apartment.dto.MolitAptRentItem;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.YearMonth;
import java.util.List;

@Component
public class MolitAptRentClient {

    private static final String ENDPOINT =
            "https://apis.data.go.kr/1613000/RTMSDataSvcAptRent/getRTMSDataSvcAptRent";

    private final MolitRentClient<MolitAptRentItem> client;

    public MolitAptRentClient(RestClient.Builder restClientBuilder,
                              @Qualifier("externalXmlMapper") XmlMapper xmlMapper,
                              @Value("${app.data-go-kr.service-key:}") String serviceKey) {
        this.client = new MolitRentClient<>(
                restClientBuilder.build(), xmlMapper, serviceKey, ENDPOINT, MolitAptRentItem.class);
    }

    public List<MolitAptRentItem> fetchAll(String lawdCd, YearMonth dealYmd) {
        return client.fetchAll(lawdCd, dealYmd);
    }
}
