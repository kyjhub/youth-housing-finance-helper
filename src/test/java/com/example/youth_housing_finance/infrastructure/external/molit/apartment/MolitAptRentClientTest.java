package com.example.youth_housing_finance.infrastructure.external.molit.apartment;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MolitAptRentClientTest {

    @Test
    void 데이터없음_응답은_예외가_아닌_빈_목록으로_반환() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        MolitAptRentClient client = new MolitAptRentClient(builder, new XmlMapper(), "service-key");

        server.expect(queryParam("LAWD_CD", "11110"))
                .andExpect(queryParam("DEAL_YMD", "202607"))
                .andRespond(withSuccess("""
                        <response>
                          <header><resultCode>03</resultCode><resultMsg>No Data</resultMsg></header>
                        </response>
                        """, MediaType.APPLICATION_XML));

        assertThat(client.fetchAll("11110", YearMonth.of(2026, 7))).isEmpty();
        server.verify();
    }
}
