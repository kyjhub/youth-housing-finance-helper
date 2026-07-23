package com.example.youth_housing_finance.infrastructure.external.youthpolicy.dto;

import java.util.List;

public record YouthPolicyApiResponse(
        Integer resultCode,
        String resultMessage,
        Result result
) {
    public record Result(Pagging pagging, List<YouthPolicyItem> youthPolicyList) {
    }

    public record Pagging(int totCount, int pageNum, int pageSize) {
    }
}
