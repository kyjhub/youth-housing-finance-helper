package com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance;

import com.example.youth_housing_finance.infrastructure.external.youthpolicy.dto.YouthPolicyItem;
import com.example.youth_housing_finance.infrastructure.external.youthpolicy.relevance.dto.RelevanceVerdict;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@Slf4j
public class HousingRelevanceClassifier {

    private final ClaudeApiClient claudeApiClient;
    private final int batchSize;

    public HousingRelevanceClassifier(
            ClaudeApiClient claudeApiClient,
            @Value("${app.claude.housing-relevance.batch-size:25}") int batchSize) {
        if (batchSize < 1) {
            throw new IllegalArgumentException("Claude 관련성 분류 batch-size는 1 이상이어야 합니다");
        }
        this.claudeApiClient = claudeApiClient;
        this.batchSize = batchSize;
    }

    public List<YouthPolicyItem> filterRelevant(List<YouthPolicyItem> candidates) {
        List<YouthPolicyItem> relevantPolicies = new ArrayList<>();

        for (int fromIndex = 0; fromIndex < candidates.size(); fromIndex += batchSize) {
            int toIndex = Math.min(fromIndex + batchSize, candidates.size());
            List<YouthPolicyItem> batch = candidates.subList(fromIndex, toIndex);
            relevantPolicies.addAll(filterBatch(batch));
        }

        log.info("Claude 주거 관련성 분류 완료. 후보={}건, 관련={}건, 제외={}건",
                candidates.size(), relevantPolicies.size(), candidates.size() - relevantPolicies.size());
        return List.copyOf(relevantPolicies);
    }

    private List<YouthPolicyItem> filterBatch(List<YouthPolicyItem> batch) {
        try {
            return applyVerdicts(batch, claudeApiClient.classify(batch));
        } catch (Exception e) {
            log.error("Claude 주거 관련성 분류 실패. 해당 배치 {}건을 모두 포함합니다", batch.size(), e);
            return List.copyOf(batch);
        }
    }

    private List<YouthPolicyItem> applyVerdicts(List<YouthPolicyItem> batch, List<RelevanceVerdict> verdicts) {
        Set<String> candidateNumbers = new HashSet<>();
        batch.forEach(item -> candidateNumbers.add(item.plcyNo()));

        Map<String, Boolean> relevanceByPolicyNumber = new HashMap<>();
        for (RelevanceVerdict verdict : verdicts) {
            if (verdict == null || verdict.plcyNo() == null || !candidateNumbers.contains(verdict.plcyNo())) {
                log.warn("Claude가 요청하지 않은 정책 판정을 반환해 무시합니다. plcyNo={}",
                        verdict == null ? null : verdict.plcyNo());
                continue;
            }
            Boolean previous = relevanceByPolicyNumber.putIfAbsent(verdict.plcyNo(), verdict.relevant());
            if (previous != null) {
                log.warn("Claude가 동일 정책 판정을 중복 반환해 첫 판정을 사용합니다. plcyNo={}", verdict.plcyNo());
            }
        }

        return batch.stream()
                .filter(item -> isRelevantOrFailOpen(item, relevanceByPolicyNumber))
                .toList();
    }

    private boolean isRelevantOrFailOpen(YouthPolicyItem item, Map<String, Boolean> relevanceByPolicyNumber) {
        Boolean relevant = relevanceByPolicyNumber.get(item.plcyNo());
        if (relevant == null) {
            log.warn("Claude 판정이 누락되어 정책을 포함합니다. plcyNo={}", item.plcyNo());
            return true;
        }
        return relevant;
    }
}
