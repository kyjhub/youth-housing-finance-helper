package com.example.youth_housing_finance.infrastructure.external.loaneligibility;

import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleExtractionResult;
import com.example.youth_housing_finance.domain.loan.authoring.EligibilityRuleExtractor;
import com.example.youth_housing_finance.domain.loan.authoring.UnsupportedCondition;
import com.example.youth_housing_finance.domain.loan.eligibility.EligibilityRuleLanguageRegistry;
import com.example.youth_housing_finance.domain.loan.model.LoanHousingType;
import com.example.youth_housing_finance.infrastructure.external.loaneligibility.dto.EligibilityExtractionToolInput;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Anthropic API 대신 로컬 Claude Code CLI(Pro 구독)로 자격요건 규칙 초안을 추출하는
 * <b>테스트 전용</b> {@link EligibilityRuleExtractor} 구현체.
 *
 * <p>운영 경로인 {@link ClaudeEligibilityRuleExtractor}와의 차이 두 가지를 알고 써야 한다.</p>
 * <ol>
 *   <li><b>출력 스키마를 강제하지 못한다.</b> Messages API는 {@code tool_choice}로 tool_use를
 *       강제하지만 CLI에는 그런 수단이 없다. 프롬프트로 "JSON만 출력"을 지시하고 결과 텍스트에서
 *       JSON을 긁어내므로, 모델이 설명을 덧붙이면 파싱이 실패할 수 있다.</li>
 *   <li><b>원문 스냅샷의 형태가 다르다.</b> API 경로는 {@code web_fetch_tool_result} 블록을 그대로
 *       저장하지만, CLI는 도구 실행 내역을 최종 결과에 남기지 않는다. 여기서는 CLI 응답 봉투 전체를
 *       {@code rawResponse}로 저장한다.</li>
 * </ol>
 *
 * <p>따라서 이 구현체로 통과했다고 해서 운영 경로가 같은 결과를 낸다고 단정할 수 없다.
 * 규칙 언어·프롬프트·검증기가 실제 공식 페이지에 대해 동작하는지 확인하는 용도로만 쓴다.</p>
 */
public class ClaudeCliEligibilityRuleExtractor implements EligibilityRuleExtractor {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(5);

    /** 출력이 JSON 객체 하나만 나오도록 강제하는 CLI 전용 추가 지시. */
    private static final String JSON_ONLY_INSTRUCTION = """

            ## 출력 형식 (반드시 지킬 것)

            답변은 JSON 객체 하나만 출력한다. 마크다운 코드펜스, 머리말, 설명, 요약을 일절 덧붙이지 않는다.
            객체는 정확히 다음 네 개의 키를 가진다.

            {
              "ruleDefinition": { ... },
              "supportedHousingTypes": ["JEONSE"],
              "cautionText": "...",
              "unsupportedConditions": [{"sourceText":"...","reason":"...","reviewType":"..."}]
            }
            """;

    private final ObjectMapper objectMapper;
    private final String model;
    private final Duration timeout;

    public ClaudeCliEligibilityRuleExtractor(ObjectMapper objectMapper, String model) {
        this(objectMapper, model, DEFAULT_TIMEOUT);
    }

    public ClaudeCliEligibilityRuleExtractor(ObjectMapper objectMapper, String model, Duration timeout) {
        this.objectMapper = objectMapper;
        this.model = model;
        this.timeout = timeout;
    }

    @Override
    public EligibilityRuleExtractionResult extract(String officialUrl, EligibilityRuleLanguageRegistry registry) {
        String prompt = EligibilityRuleExtractionPrompt.systemPrompt(registry)
                + JSON_ONLY_INSTRUCTION
                + "\n\n"
                + EligibilityRuleExtractionPrompt.userMessage(officialUrl);

        JsonNode envelope = runCli(prompt);
        String resultText = envelope.path("result").asText("");
        if (resultText.isBlank()) {
            throw new IllegalStateException("Claude CLI가 빈 결과를 반환했습니다: " + envelope.path("subtype").asText());
        }

        EligibilityExtractionToolInput toolInput = parseToolInput(resultText);
        return toDomainResult(toolInput, envelope);
    }

    private JsonNode runCli(String prompt) {
        Path workingDirectory = createNeutralWorkingDirectory();
        Path stdoutFile = workingDirectory.resolve("stdout.json");
        Path stderrFile = workingDirectory.resolve("stderr.log");

        // 출력을 파일로 넘긴다. 스트림을 직접 읽으면 readAllBytes()가 프로세스 종료까지 블로킹해
        // 아래 waitFor(timeout)이 사실상 무력화된다.
        ProcessBuilder builder = new ProcessBuilder(
                "claude",
                "--print",
                "--output-format", "json",
                "--model", model,
                // 공식 페이지를 읽어야 하므로 WebFetch만 허용하고 나머지 도구는 쓰지 않는다.
                "--allowedTools", "WebFetch",
                "--disallowedTools", "Bash Edit Write Read Task WebSearch")
                .directory(workingDirectory.toFile())
                .redirectOutput(stdoutFile.toFile())
                .redirectError(stderrFile.toFile());

        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Claude CLI를 실행할 수 없습니다. `claude`가 PATH에 있는지 확인하세요.", e);
        }

        try {
            try (OutputStream stdin = process.getOutputStream()) {
                stdin.write(prompt.getBytes(StandardCharsets.UTF_8));
            }

            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException(
                        "Claude CLI 호출이 " + timeout.toMinutes() + "분 안에 끝나지 않았습니다");
            }
            if (process.exitValue() != 0) {
                throw new IllegalStateException("Claude CLI가 비정상 종료했습니다(exit="
                        + process.exitValue() + "): " + readIfExists(stderrFile));
            }

            JsonNode envelope = objectMapper.readTree(readIfExists(stdoutFile));
            if (envelope.path("is_error").asBoolean(false)) {
                throw new IllegalStateException("Claude CLI가 오류를 반환했습니다: " + envelope.path("result").asText());
            }
            return envelope;
        } catch (IOException e) {
            throw new IllegalStateException("Claude CLI 응답을 읽을 수 없습니다", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Claude CLI 호출이 중단됐습니다", e);
        }
    }

    private String readIfExists(Path path) throws IOException {
        return Files.exists(path) ? Files.readString(path, StandardCharsets.UTF_8) : "";
    }

    /**
     * 프로젝트 디렉터리에서 실행하면 CLAUDE.md와 프로젝트 설정이 함께 로드되어 추출 결과가
     * 흔들릴 수 있으므로 빈 임시 디렉터리에서 실행한다.
     */
    private Path createNeutralWorkingDirectory() {
        try {
            return Files.createTempDirectory("claude-cli-extractor");
        } catch (IOException e) {
            throw new IllegalStateException("CLI 실행용 임시 디렉터리를 만들 수 없습니다", e);
        }
    }

    /** CLI는 스키마를 강제하지 못하므로 코드펜스와 앞뒤 설명이 섞여 있을 수 있다. */
    private EligibilityExtractionToolInput parseToolInput(String resultText) {
        String json = stripToJsonObject(resultText);
        try {
            return objectMapper.readValue(json, EligibilityExtractionToolInput.class);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Claude CLI 출력에서 규칙 초안 JSON을 파싱하지 못했습니다. 원문:\n" + resultText, e);
        }
    }

    private String stripToJsonObject(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int closingFence = trimmed.lastIndexOf("```");
            if (firstNewline >= 0 && closingFence > firstNewline) {
                trimmed = trimmed.substring(firstNewline + 1, closingFence).trim();
            }
        }
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("Claude CLI 출력에 JSON 객체가 없습니다. 원문:\n" + text);
        }
        return trimmed.substring(start, end + 1);
    }

    private EligibilityRuleExtractionResult toDomainResult(
            EligibilityExtractionToolInput toolInput, JsonNode envelope) {
        Set<LoanHousingType> supportedHousingTypes = toolInput.supportedHousingTypes() == null
                ? Set.of()
                : toolInput.supportedHousingTypes().stream()
                        .map(LoanHousingType::valueOf)
                        .collect(Collectors.toUnmodifiableSet());

        List<UnsupportedCondition> unsupportedConditions = toolInput.unsupportedConditions() == null
                ? List.of()
                : toolInput.unsupportedConditions().stream()
                        .map(dto -> new UnsupportedCondition(dto.sourceText(), dto.reason(), dto.reviewType()))
                        .toList();

        return new EligibilityRuleExtractionResult(
                "claude-cli:" + model,
                toolInput.ruleDefinition(),
                supportedHousingTypes,
                toolInput.cautionText(),
                unsupportedConditions,
                envelope);
    }
}
