package com.example.youth_housing_finance.domain.port;

/**
 * 외부 데이터 소스가 자신의 전용 테이블을 동기화하는 계약.
 * 새 소스를 추가할 때는 구현체를 Spring Bean으로 등록하면 되고,
 * 이 인터페이스나 동기화 배치 코드는 수정하지 않는다.
 */
public interface ExternalDataSyncPort {

    SyncResult sync();

    String sourceName();
}
