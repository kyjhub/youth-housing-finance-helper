package com.example.youth_housing_finance.domain.port;

import com.example.youth_housing_finance.domain.model.MarketPriceReference;

import java.util.List;

public interface MarketPriceProvider {

    List<MarketPriceReference> fetchAll();

    String sourceName();
}
