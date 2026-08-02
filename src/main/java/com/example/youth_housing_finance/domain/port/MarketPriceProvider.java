package com.example.youth_housing_finance.domain.port;

import com.example.youth_housing_finance.domain.model.MolitTransactionSnapshot;

import java.util.List;

public interface MarketPriceProvider {

    List<MolitTransactionSnapshot> fetchAll();

    String sourceName();
}
