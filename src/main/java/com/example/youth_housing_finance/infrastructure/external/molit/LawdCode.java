package com.example.youth_housing_finance.infrastructure.external.molit;

/**
 * 국토교통부 API의 시군구 조회 코드다.
 *
 * <p>전국 코드는 code.go.kr의 법정동코드 전체자료로 검증한 값만 추가한다.</p>
 */
public enum LawdCode {
    JONGNO("11110", "종로구", "서울");

    private final String code;
    private final String districtName;
    private final String regionGroup;

    LawdCode(String code, String districtName, String regionGroup) {
        this.code = code;
        this.districtName = districtName;
        this.regionGroup = regionGroup;
    }

    public String code() {
        return code;
    }

    public String districtName() {
        return districtName;
    }

    public String regionGroup() {
        return regionGroup;
    }
}
