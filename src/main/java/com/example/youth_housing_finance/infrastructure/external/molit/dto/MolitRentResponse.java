package com.example.youth_housing_finance.infrastructure.external.molit.dto;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

@JacksonXmlRootElement(localName = "response")
public record MolitRentResponse<T>(Header header, Body<T> body) {

    public record Header(String resultCode, String resultMsg) {
    }

    public record Body<T>(Items<T> items, int numOfRows, int pageNo, int totalCount) {
    }

    public record Items<T>(
            @JacksonXmlElementWrapper(useWrapping = false)
            @JacksonXmlProperty(localName = "item")
            List<T> item
    ) {
    }
}
