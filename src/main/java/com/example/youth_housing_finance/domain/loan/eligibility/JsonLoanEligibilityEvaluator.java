package com.example.youth_housing_finance.domain.loan.eligibility;

import com.example.youth_housing_finance.domain.loan.model.EligibilityRuleSet;
import com.example.youth_housing_finance.domain.loan.model.LegalDongCode;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicantProfile;
import com.example.youth_housing_finance.domain.loan.model.LoanApplicationScenario;
import com.example.youth_housing_finance.domain.loan.model.OwnedHome;
import com.example.youth_housing_finance.domain.loan.model.RegulationType;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class JsonLoanEligibilityEvaluator implements LoanEligibilityEvaluator {

    private static final String APPLICANT_CATEGORY = "APPLICANT";

    private final RegulatedAreaChecker regulatedAreaChecker;

    // 사용자 정보만 평가
    @Override
    public LoanEligibilityDecision evaluate(LoanApplicantProfile applicant, EligibilityRuleSet ruleSet, LocalDate applicationDate)
    {
        validateCommonArguments(applicant, ruleSet, applicationDate);

        JsonNode applicantRule = findTopLevelCategory(ruleSet.ruleDefinition(), APPLICANT_CATEGORY);
        EvaluationContext context = new EvaluationContext(applicant, null, applicationDate);
        RuleEvaluationResult result = evaluateNode(applicantRule, context);

        return new LoanEligibilityDecision(
                ruleSet.productId(),
                EvaluationScope.APPLICANT_ONLY,
                result.status(),
                Map.of(APPLICANT_CATEGORY, result.status()),
                result,
                ruleSet.cautionText());
    }

    // 사용자+대상주택 평가
    @Override
    public LoanEligibilityDecision evaluate(
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario,
            EligibilityRuleSet ruleSet,
            LocalDate applicationDate
    )
    {
        validateCommonArguments(applicant, ruleSet, applicationDate);
        Objects.requireNonNull(scenario, "대출 신청 시나리오는 null일 수 없습니다");

        EvaluationContext context = new EvaluationContext(
                applicant,
                scenario,
                applicationDate);
        RuleEvaluationResult result = evaluateNode(ruleSet.ruleDefinition(), context);

        return new LoanEligibilityDecision(
                ruleSet.productId(),
                EvaluationScope.FULL,
                result.status(),
                collectTopLevelCategoryResults(result),
                result,
                ruleSet.cautionText());
    }

    private void validateCommonArguments(
            LoanApplicantProfile applicant,
            EligibilityRuleSet ruleSet,
            LocalDate applicationDate
    ) {
        Objects.requireNonNull(applicant, "대출 신청자 정보는 null일 수 없습니다");
        Objects.requireNonNull(ruleSet, "대출 자격요건 규칙은 null일 수 없습니다");
        Objects.requireNonNull(ruleSet.ruleDefinition(), "규칙 정의는 null일 수 없습니다");
        Objects.requireNonNull(applicationDate, "대출접수 기준일은 null일 수 없습니다");
    }

    private JsonNode findTopLevelCategory(JsonNode ruleDefinition, String category)
    {
        JsonNode children = ruleDefinition.path("children");
        if (!children.isArray())
        {
            throw invalidRule("최상위 규칙에 children 배열이 없습니다");
        }

        JsonNode matched = null;
        for (JsonNode child : children)
        {
            if (category.equals(child.path("category").asText()))
            {
                if (matched != null)
                {
                    throw invalidRule("최상위 category가 중복되었습니다: " + category);
                }
                matched = child;
            }
        }

        if (matched == null)
        {
            throw invalidRule("최상위 category를 찾을 수 없습니다: " + category);
        }
        return matched;
    }

    private RuleEvaluationResult evaluateNode(JsonNode ruleDefinition, EvaluationContext context)
    {
        String type = requiredText(ruleDefinition, "type");
        return switch (type) {
            case "ALL_OF" -> evaluateAll(ruleDefinition, context);
            case "ANY_OF" -> evaluateAny(ruleDefinition, context);
            case "NOT" -> evaluateNot(ruleDefinition, context);
            case "CONDITION" -> evaluateCondition(ruleDefinition, context);
            default -> throw invalidRule("지원하지 않는 규칙 노드입니다: " + type);
        };
    }

    private RuleEvaluationResult evaluateAll(JsonNode node, EvaluationContext context)
    {
        List<RuleEvaluationResult> children = evaluateChildren(node, context);
        EvaluationStatus status = children.stream()
                .map(RuleEvaluationResult::status)
                .reduce(EvaluationStatus.PASS, this::combineAll);
        return groupResult(node, status, children);
    }

    private RuleEvaluationResult evaluateAny(
            JsonNode node,
            EvaluationContext context
    ) {
        List<RuleEvaluationResult> children = evaluateChildren(node, context);
        EvaluationStatus status = children.stream()
                .map(RuleEvaluationResult::status)
                .reduce(EvaluationStatus.FAIL, this::combineAny);
        return groupResult(node, status, children);
    }

    private RuleEvaluationResult evaluateNot(JsonNode node, EvaluationContext context)
    {
        List<RuleEvaluationResult> children = evaluateChildren(node, context);
        if (children.size() != 1) {
            throw invalidRule("NOT 노드는 하나의 자식만 가져야 합니다");
        }

        EvaluationStatus childStatus = children.getFirst().status();
        EvaluationStatus status = switch (childStatus) {
            case PASS -> EvaluationStatus.FAIL;
            case FAIL -> EvaluationStatus.PASS;
            case UNKNOWN -> EvaluationStatus.UNKNOWN;
        };
        return groupResult(node, status, children);
    }

    private List<RuleEvaluationResult> evaluateChildren(JsonNode node, EvaluationContext context)
    {
        JsonNode childNodes = node.path("children");
        if (!childNodes.isArray() || childNodes.isEmpty()) {
            throw invalidRule(requiredText(node, "type")
                    + " 노드는 하나 이상의 자식을 가져야 합니다");
        }

        List<RuleEvaluationResult> results = new ArrayList<>();
        childNodes.forEach(child -> results.add(evaluateNode(child, context)));
        return List.copyOf(results);
    }

    private RuleEvaluationResult evaluateCondition(JsonNode node, EvaluationContext context)
    {
        String field = requiredText(node, "field");
        String operator = requiredText(node, "operator");
        JsonNode expectedValue = node.get("expectedValue");
        if (expectedValue == null || expectedValue.isNull()) {
            throw invalidRule("expectedValue가 없습니다: " + field);
        }

        Object actualValue = resolveField(field, context);
        EvaluationStatus status = isUnknownValue(actualValue)
                ? EvaluationStatus.UNKNOWN
                : compare(actualValue, operator, expectedValue, context.applicationDate());

        return new RuleEvaluationResult(
                status,
                "CONDITION",
                optionalText(node, "category"),
                field,
                operator,
                stringify(actualValue),
                expectedValue,
                List.of());
    }

    private boolean isUnknownValue(Object actualValue) {
        return actualValue == null
                || actualValue instanceof Enum<?> enumValue
                && "UNKNOWN".equals(enumValue.name());
    }

    private Object resolveField(String field, EvaluationContext context)
    {
        LoanApplicantProfile applicant = context.applicant();
        LoanApplicationScenario scenario = context.scenario();

        return switch (field) {
            case "AGE" -> applicant.birthDate() == null
                    ? null
                    : applicant.ageAt(context.applicationDate());
            case "MARITAL_STATUS" -> applicant.maritalStatus();
            case "MARRIAGE_DURATION_MONTHS" -> applicant.marriageDurationMonths();
            case "CURRENT_HOUSEHOLD_ROLE" -> applicant.householdRole();
            case "IS_SINGLE_HOUSEHOLD_HEAD" -> applicant.singleHouseholdHead();
            case "ALL_HOUSEHOLD_MEMBERS_HOMELESS" ->
                    applicant.allHouseholdMembersHomeless();
            case "ANNUAL_INCOME" -> applicant.annualIncome();
            case "IS_DUAL_INCOME_HOUSEHOLD" -> applicant.dualIncomeHousehold();
            case "EMPLOYMENT_STATUS" -> applicant.employmentStatus();
            case "EMPLOYMENT_DURATION_MONTHS" -> applicant.employmentDurationMonths();
            case "NET_ASSET" -> applicant.netAsset();
            case "CHILD_COUNT" -> applicant.childCount();
            case "YOUNGEST_CHILD_BIRTH_DATE" -> applicant.youngestChildBirthDate();
            case "OWNED_HOME_COUNT" -> applicant.ownedHomes() == null
                    ? null
                    : applicant.ownedHomes().size();
            case "OWNED_HOME_TYPE" -> soleOwnedHome(applicant) == null
                    ? null
                    : soleOwnedHome(applicant).homeType();
            case "OWNED_HOME_PRICE" -> soleOwnedHome(applicant) == null
                    ? null
                    : soleOwnedHome(applicant).price();
            case "OWNED_HOME_PURCHASE_DATE" -> soleOwnedHome(applicant) == null
                    ? null
                    : soleOwnedHome(applicant).purchaseDate();
            case "OWNED_HOME_IS_SPECULATIVE_OR_OVERHEATED_AREA" ->
                    isSoleOwnedHomeInSpeculativeOrOverheatedArea(applicant);
            case "TARGET_HOUSE_TYPE" ->
                    scenario == null ? null : scenario.targetHouseType();
            case "TARGET_HOUSE_DEPOSIT" -> scenario == null ? null : scenario.deposit();
            case "TARGET_HOUSE_MONTHLY_RENT" ->
                    scenario == null ? null : scenario.monthlyRent();
            case "TARGET_HOUSE_EXCLUSIVE_AREA" ->
                    scenario == null ? null : scenario.exclusiveArea();
            case "TARGET_HOUSE_IS_METROPOLITAN" ->
                    scenario == null ? null : isMetropolitan(scenario.desiredRegion());
            case "TARGET_HOUSE_IS_EUP_MYEON" ->
                    scenario == null ? null : isEupMyeon(scenario.desiredRegion());
            case "TARGET_HOUSE_URBAN_AREA_STATUS" ->
                    scenario == null ? null : scenario.targetHouseUrbanAreaStatus();
            default -> throw invalidRule("지원하지 않는 규칙 필드입니다: " + field);
        };
    }

    private EvaluationStatus compare(Object actual, String operator, JsonNode expected, LocalDate applicationDate)
    {
        return switch (operator) {
            case "EQ" -> status(equalsExpected(actual, expected));
            case "IN" -> status(inExpected(actual, expected));
            case "LTE" -> status(compareOrdered(actual, expected) <= 0);
            case "GT" -> status(compareOrdered(actual, expected) > 0);
            case "GTE" -> status(compareOrdered(actual, expected) >= 0);
            case "BETWEEN" -> status(between(actual, expected));
            case "WITHIN_YEARS" ->
                    status(withinYears(actual, expected, applicationDate));
            default -> throw invalidRule("지원하지 않는 비교 연산자입니다: " + operator);
        };
    }

    private boolean equalsExpected(Object actual, JsonNode expected) {
        if (actual instanceof Boolean value) {
            require(expected.isBoolean(), "boolean 기준값이 필요합니다");
            return value == expected.booleanValue();
        }
        if (actual instanceof Number value) {
            require(expected.isNumber(), "숫자 기준값이 필요합니다");
            return toBigDecimal(value).compareTo(expected.decimalValue()) == 0;
        }
        if (actual instanceof LocalDate value) {
            return value.equals(parseDate(expected));
        }
        if (actual instanceof Enum<?> value) {
            require(expected.isTextual(), "enum 문자열 기준값이 필요합니다");
            return value.name().equals(expected.textValue());
        }
        require(expected.isTextual(), "문자열 기준값이 필요합니다");
        return actual.toString().equals(expected.textValue());
    }

    private boolean inExpected(Object actual, JsonNode expected)
    {
        require(expected.isArray(), "IN 연산자는 배열 기준값이 필요합니다");
        for (JsonNode candidate : expected) {
            if (equalsExpected(actual, candidate)) {
                return true;
            }
        }
        return false;
    }

    private int compareOrdered(Object actual, JsonNode expected) {
        if (actual instanceof Number value) {
            require(expected.isNumber(), "숫자 기준값이 필요합니다");
            return toBigDecimal(value).compareTo(expected.decimalValue());
        }
        if (actual instanceof LocalDate value) {
            return value.compareTo(parseDate(expected));
        }
        throw invalidRule("순서 비교를 지원하지 않는 실제값 타입입니다: "
                + actual.getClass().getSimpleName());
    }

    private boolean between(Object actual, JsonNode expected) {
        require(expected.isObject(), "BETWEEN 연산자는 객체 기준값이 필요합니다");
        JsonNode min = expected.get("min");
        JsonNode max = expected.get("max");
        require(min != null && max != null, "BETWEEN에는 min과 max가 필요합니다");
        return compareOrdered(actual, min) >= 0
                && compareOrdered(actual, max) <= 0;
    }

    private boolean withinYears(
            Object actual,
            JsonNode expected,
            LocalDate applicationDate
    ) {
        if (!(actual instanceof LocalDate date)) {
            throw invalidRule("WITHIN_YEARS는 날짜 필드에만 사용할 수 있습니다");
        }
        require(expected.canConvertToInt(), "WITHIN_YEARS에는 정수 기준값이 필요합니다");
        int years = expected.intValue();
        require(years >= 0, "WITHIN_YEARS 기준값은 0 이상이어야 합니다");

        return !date.isBefore(applicationDate.minusYears(years))
                && !date.isAfter(applicationDate);
    }

    private Boolean isMetropolitan(LegalDongCode region) {
        if (region == null || region.code() == null || region.code().length() < 2) {
            return null;
        }
        String sidoCode = region.code().substring(0, 2);
        return switch (sidoCode) {
            case "11", "28", "41" -> true;
            default -> false;
        };
    }

    private OwnedHome soleOwnedHome(LoanApplicantProfile applicant) {
        if (applicant.ownedHomes() == null
                || applicant.ownedHomes().size() != 1) {
            return null;
        }
        return applicant.ownedHomes().getFirst();
    }

    private Boolean isSoleOwnedHomeInSpeculativeOrOverheatedArea(
            LoanApplicantProfile applicant
    ) {
        OwnedHome ownedHome = soleOwnedHome(applicant);
        if (ownedHome == null || ownedHome.lawdCode() == null) {
            return null;
        }
        return regulatedAreaChecker.isRegulated(
                ownedHome.lawdCode(),
                RegulationType.SPECULATIVE_DISTRICT)
                || regulatedAreaChecker.isRegulated(
                ownedHome.lawdCode(),
                RegulationType.SPECULATIVE_OVERHEATED_DISTRICT);
    }

    private Boolean isEupMyeon(LegalDongCode region) {
        if (region == null || region.name() == null || region.name().isBlank()) {
            return null;
        }
        for (String part : region.name().trim().split("\\s+")) {
            if (part.endsWith("읍") || part.endsWith("면")) {
                return true;
            }
        }
        return false;
    }

    private Map<String, EvaluationStatus> collectTopLevelCategoryResults(
            RuleEvaluationResult root
    ) {
        Map<String, EvaluationStatus> results = new LinkedHashMap<>();
        for (RuleEvaluationResult child : root.children()) {
            if (child.category() == null || child.category().isBlank()) {
                continue;
            }
            if (results.putIfAbsent(child.category(), child.status()) != null) {
                throw invalidRule("최상위 category가 중복되었습니다: " + child.category());
            }
        }
        return Map.copyOf(results);
    }

    private RuleEvaluationResult groupResult(JsonNode node, EvaluationStatus status, List<RuleEvaluationResult> children)
    {
        return new RuleEvaluationResult(
                status,
                requiredText(node, "type"),
                optionalText(node, "category"),
                null,
                null,
                null,
                null,
                children);
    }

    private EvaluationStatus combineAll(
            EvaluationStatus left,
            EvaluationStatus right
    ) {
        if (left == EvaluationStatus.FAIL || right == EvaluationStatus.FAIL) {
            return EvaluationStatus.FAIL;
        }
        if (left == EvaluationStatus.UNKNOWN || right == EvaluationStatus.UNKNOWN) {
            return EvaluationStatus.UNKNOWN;
        }
        return EvaluationStatus.PASS;
    }

    private EvaluationStatus combineAny(
            EvaluationStatus left,
            EvaluationStatus right
    ) {
        if (left == EvaluationStatus.PASS || right == EvaluationStatus.PASS) {
            return EvaluationStatus.PASS;
        }
        if (left == EvaluationStatus.UNKNOWN || right == EvaluationStatus.UNKNOWN) {
            return EvaluationStatus.UNKNOWN;
        }
        return EvaluationStatus.FAIL;
    }

    private EvaluationStatus status(boolean matched) {
        return matched ? EvaluationStatus.PASS : EvaluationStatus.FAIL;
    }

    private BigDecimal toBigDecimal(Number value) {
        return new BigDecimal(value.toString());
    }

    private LocalDate parseDate(JsonNode value) {
        require(value.isTextual(), "날짜 문자열 기준값이 필요합니다");
        try {
            return LocalDate.parse(value.textValue());
        } catch (RuntimeException e) {
            throw invalidRule("잘못된 날짜 기준값입니다: " + value.textValue());
        }
    }

    private String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isTextual() || value.textValue().isBlank()) {
            throw invalidRule(field + " 문자열 값이 없습니다");
        }
        return value.textValue();
    }

    private String optionalText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isTextual() ? value.textValue() : null;
    }

    private String stringify(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Enum<?> enumValue
                ? enumValue.name()
                : value.toString();
    }

    private void require(boolean condition, String message) {
        if (!condition) {
            throw invalidRule(message);
        }
    }

    private IllegalArgumentException invalidRule(String message) {
        return new IllegalArgumentException("잘못된 대출 자격요건 규칙: " + message);
    }

    private record EvaluationContext(
            LoanApplicantProfile applicant,
            LoanApplicationScenario scenario,
            LocalDate applicationDate)
    {
    }
}
