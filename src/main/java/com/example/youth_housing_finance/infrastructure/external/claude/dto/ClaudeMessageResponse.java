package com.example.youth_housing_finance.infrastructure.external.claude.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Anthropic Messages API 응답의 공용 껍데기.
 *
 * <p>{@code content} 블록의 실제 형태는 기능마다 다르므로(툴 이름도 입력 스키마도 다르다)
 * 타입 파라미터로 받는다. 기능별 블록 타입은 해당 기능 패키지에 두고 이 공용 record가
 * 특정 기능의 DTO를 알지 않게 한다.</p>
 *
 * <p>원문 스냅샷을 그대로 보존해야 하는 호출부(예: 자격요건 규칙 추출)는 이 record 대신
 * {@code JsonNode}로 응답을 받아 {@code content} 배열을 통째로 저장한다 —
 * 서버사이드 툴 결과 블록까지 남겨야 하기 때문이다.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ClaudeMessageResponse<T>(
        List<T> content,
        String stop_reason
) {
}
