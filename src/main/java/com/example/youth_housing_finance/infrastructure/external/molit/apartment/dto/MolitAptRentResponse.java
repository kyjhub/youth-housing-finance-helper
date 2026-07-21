package com.example.youth_housing_finance.infrastructure.external.molit.apartment.dto;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

@JacksonXmlRootElement(localName = "response")
public record MolitAptRentResponse(Header header, Body body) {

    public record Header(String resultCode, String resultMsg) {
    }

    public record Body(Items items, int numOfRows, int pageNo, int totalCount) {
    }

    public record Items(
            @JacksonXmlElementWrapper(useWrapping = false)
            @JacksonXmlProperty(localName = "item")
            List<Item> item
    ) {
    }

    public record Item(
            String sggCd,
            String umdNm,
            String aptNm,
            String dealYear,
            String dealMonth,
            String dealDay,
            String deposit,
            String monthlyRent,
            String excluUseAr,
            String floor,
            String buildYear,
            String jibun,
            String aptSeq,
            String contractTerm,
            String contractType,
            String preDeposit,
            String preMonthlyRent,
            String roadnm,
            String roadnmbcd,
            String roadnmbonbun,
            String roadnmbubun,
            String roadnmcd,
            String roadnmseq,
            String roadnmsggcd,
            String useRRRight
    ) {
    }
}
