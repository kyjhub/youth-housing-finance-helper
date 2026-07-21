package com.example.youth_housing_finance.domain.port;

import com.example.youth_housing_finance.domain.model.SupportProgram;

import java.util.List;

/**
 * 정책/대출 상품 후보를 제공하는 외부 데이터소스의 계약.
 * 온통청년 API, 금융상품 수동 큐레이션 시드 등 서로 다른 소스가 각자 이 인터페이스를 구현한다.
 * 새 소스를 추가할 때는 구현체를 하나 더 만들어 빈으로 등록하면 되고, 이 인터페이스나 이를 사용하는
 * 배치/도메인 코드는 수정하지 않는다.
 */
public interface PolicyDataPort {

    List<SupportProgram> fetch();

    String sourceName();
}
