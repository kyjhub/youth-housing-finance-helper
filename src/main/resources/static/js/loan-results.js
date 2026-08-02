(() => {
    "use strict";

    const APPLICANT_KEY = "loanApplicantProfile";
    const SCENARIO_KEY = "loanApplicationScenario";
    const COST_KEY = "monthlyHousingCostExtras";
    const mode = document.body.dataset.resultMode;
    const loading = document.getElementById("result-loading");
    const errorState = document.getElementById("result-error");
    const errorMessage = document.getElementById("result-error-message");
    const content = document.getElementById("result-content");
    const resultList = document.getElementById("result-list");
    const resultCount = document.getElementById("result-count");
    const emptyState = document.getElementById("result-empty");
    const targetSummary = document.getElementById("target-summary");
    const maintenanceFeeInput = document.getElementById("calculator-maintenance-fee");
    const utilitiesInput = document.getElementById("calculator-utilities");
    const calculatorMonthlyRent = document.getElementById("calculator-monthly-rent");
    const housingCostNotice = document.getElementById("housing-cost-notice");
    const nearestTransactionSection = document.getElementById("nearest-transaction-section");
    const nearestTransactionContent = document.getElementById("nearest-transaction-content");
    let currentScenario = null;

    const fieldLabels = {
        AGE: "나이",
        MARITAL_STATUS: "혼인 상태",
        MARRIAGE_DURATION_MONTHS: "혼인기간",
        CHILD_COUNT: "자녀 수",
        YOUNGEST_CHILD_BIRTH_DATE: "최연소 자녀 출생일",
        CURRENT_HOUSEHOLD_ROLE: "세대주 여부",
        IS_SINGLE_HOUSEHOLD_HEAD: "단독세대주 여부",
        ALL_HOUSEHOLD_MEMBERS_HOMELESS: "세대원 전원 무주택 여부",
        ANNUAL_INCOME: "연소득",
        IS_DUAL_INCOME_HOUSEHOLD: "맞벌이 여부",
        EMPLOYMENT_STATUS: "고용 상태",
        EMPLOYMENT_DURATION_MONTHS: "재직기간",
        TOTAL_ASSET: "총자산",
        NET_ASSET: "순자산",
        OWNED_HOME_COUNT: "보유주택 수",
        OWNED_HOME_TYPE: "보유주택 종류",
        OWNED_HOME_PRICE: "보유주택 가격",
        OWNED_HOME_PURCHASE_DATE: "보유주택 구매일",
        OWNED_HOME_IS_SPECULATIVE_OR_OVERHEATED_AREA: "보유주택의 규제지역 해당 여부",
        TARGET_HOUSE_TYPE: "대상주택 종류",
        TARGET_HOUSE_IS_METROPOLITAN: "수도권 여부",
        TARGET_HOUSE_IS_EUP_MYEON: "읍·면 여부",
        TARGET_HOUSE_URBAN_AREA_STATUS: "도시지역 여부",
        TARGET_HOUSE_EXCLUSIVE_AREA: "전용면적",
        TARGET_HOUSE_DEPOSIT: "임차보증금",
        TARGET_HOUSE_MONTHLY_RENT: "월세"
    };

    document.getElementById("retry-results").addEventListener("click", loadResults);
    initializeHousingCostCalculator();
    loadResults();

    async function loadResults() {
        showLoading();

        const applicant = readStoredJson(APPLICANT_KEY);
        if (!applicant) {
            showError("저장된 신청자 정보가 없습니다. 신청자 정보 입력 화면에서 다시 시작해 주세요.");
            return;
        }

        let endpoint = "/api/loan-recommendations/applicant";
        let body = applicant;
        if (mode === "FULL") {
            const applicationScenario = readStoredJson(SCENARIO_KEY);
            if (!applicationScenario) {
                showError("저장된 대상주택 정보가 없습니다. 대상주택 정보 입력 화면에서 다시 입력해 주세요.");
                return;
            }
            endpoint = "/api/loan-recommendations/with-target-house";
            body = { applicant, applicationScenario };
            currentScenario = applicationScenario;
            renderTargetSummary(applicationScenario);
        }

        try {
            const response = await fetch(endpoint, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(body)
            });
            if (!response.ok) {
                throw new Error(await responseMessage(response));
            }
            const payload = await response.json();
            if (mode === "FULL") {
                renderResults(payload.recommendationResult);
                renderNearestTransaction(payload.nearestMarketTransaction);
            } else {
                renderResults(payload);
            }
        } catch (error) {
            console.error("대출상품 추천 요청에 실패했습니다.", error);
            showError(error.message || "잠시 후 다시 시도해 주세요.");
        }
    }

    function renderResults(result) {
        resultList.replaceChildren();
        const recommendations = result.recommendations ?? [];
        resultCount.textContent = String(recommendations.length);
        recommendations.forEach(item => resultList.appendChild(createProductCard(item)));

        loading.hidden = true;
        errorState.hidden = true;
        content.hidden = false;
        emptyState.hidden = recommendations.length !== 0;
        resultList.hidden = recommendations.length === 0;
        updateHousingCosts();
    }

    function createProductCard(item) {
        const article = element("article", "product-card");
        const main = element("div", "product-main");
        const topLine = element("div", "product-topline");
        topLine.append(
                textElement("span", "source-label", sourceLabel(item.source)),
                statusBadge(item.status));

        const heading = element("div", "product-heading");
        const headingText = element("div");
        headingText.append(
                textElement("h2", null, item.productName),
                textElement("p", "provider", `제공기관 · ${item.providerName}`));
        heading.appendChild(headingText);

        const categories = element("div", "category-row");
        Object.entries(item.categoryResults ?? {}).forEach(([category, status]) => {
            const badge = textElement("span", `category-badge category-${status.toLowerCase()}`,
                    `${categoryLabel(category)} · ${statusLabel(status)}`);
            categories.appendChild(badge);
        });

        main.append(topLine, heading, categories);
        if (item.details) main.appendChild(createTermGrid(item.details));
        if (mode === "FULL") main.appendChild(createCalculation(item.calculation));

        if (item.status === "UNKNOWN" && item.unresolvedFields?.length) {
            const labels = item.unresolvedFields.map(field => fieldLabels[field] ?? field);
            main.appendChild(textElement("p", "unknown-fields",
                    `추가 확인 항목 · ${labels.join(", ")}`));
        }

        if (item.handlingInstitutionNames?.length) {
            const institutions = element("div", "institution-row");
            institutions.append(
                    textElement("strong", null, "업무취급기관"),
                    document.createTextNode(item.handlingInstitutionNames.join(" · ")));
            main.appendChild(institutions);
        }

        article.append(main, createDetails(item));
        return article;
    }

    function createTermGrid(details) {
        const grid = element("div", "term-grid");
        [
            ["대출금리", details.interestRate],
            ["대출한도", details.loanLimit],
            ["대출기간", details.loanPeriod]
        ].forEach(([label, value]) => {
            if (!value) return;
            const item = element("div", "term-item");
            item.append(textElement("span", null, label), textElement("strong", null, value));
            grid.appendChild(item);
        });
        return grid;
    }

    function createCalculation(calculation) {
        const section = element("section", "calculation-panel");
        section.appendChild(textElement("h3", null, "입력 조건 기준 예상 한도·월 이자"));

        if (!calculation?.available || !calculation.estimate) {
            section.appendChild(textElement("p", "calculation-unavailable",
                    calculation?.unavailableReason
                            ?? "입력한 정보로 예상 한도·이자를 계산할 수 없습니다."));
            return section;
        }

        const estimate = calculation.estimate;
        const summary = element("div", "estimate-summary");
        const limitLabel = estimate.referenceLowerLoanLimit != null
                ? "참고 한도 범위"
                : "계산된 최대 대출한도";
        const limitValue = estimate.referenceLowerLoanLimit != null
                ? formatRange(estimate.referenceLowerLoanLimit, estimate.estimatedUpperLoanLimit)
                : formatWon(estimate.estimatedUpperLoanLimit);
        summary.append(
                estimateMetric(limitLabel, limitValue),
                estimateMetric("이자 계산 적용금액", formatWon(estimate.estimatedLoanAmount)));
        section.appendChild(summary);

        const options = element("div", "interest-option-list");
        (estimate.allocationOptions ?? []).forEach(option => {
            options.appendChild(createInterestOption({
                label: allocationLabel(option.priority),
                description: componentDescription(option.components),
                minimumMonthlyInterest: option.minimumMonthlyInterest,
                maximumMonthlyInterest: option.maximumMonthlyInterest
            }));
        });
        (estimate.rateOptions ?? []).forEach(option => {
            options.appendChild(createRateOption(option));
        });
        if (options.childElementCount > 0) section.appendChild(options);

        if (estimate.reviewReasons?.length) {
            const review = element("div", "estimate-review");
            review.appendChild(textElement("strong", null, "계산에 반영하지 못한 사항"));
            const list = element("ul");
            estimate.reviewReasons.forEach(reason => list.appendChild(
                    textElement("li", null, reason)));
            review.appendChild(list);
            section.appendChild(review);
        }
        return section;
    }

    function createRateOption(option) {
        const labelParts = [option.repaymentTypeName, option.interestRateTypeName]
                .filter(Boolean);
        const label = labelParts.length ? labelParts.join(" · ") : "적용 금리";
        const description = `${formatRateRange(
                option.minimumInterestRate,
                option.maximumInterestRate)}${option.interestRateMayChange ? " · 변동 가능" : ""}`;

        if (!option.monthlyInterestCalculated) {
            const row = element("div", "interest-option unavailable-interest");
            row.append(
                    textElement("strong", null, label),
                    textElement("span", null, description),
                    textElement("p", null, "분할상환 방식은 기간·상환조건에 따라 월 납입액이 달라 월 이자를 표시하지 않습니다."));
            return row;
        }
        return createInterestOption({
            label,
            description,
            minimumMonthlyInterest: option.minimumMonthlyInterest,
            maximumMonthlyInterest: option.maximumMonthlyInterest
        });
    }

    function createInterestOption({
        label,
        description,
        minimumMonthlyInterest,
        maximumMonthlyInterest
    }) {
        const row = element("div", "interest-option");
        const heading = element("div", "interest-option-heading");
        heading.append(
                textElement("strong", null, label),
                textElement("span", null, description));
        const interest = textElement("p", "monthly-interest",
                `예상 월 이자 ${formatRange(
                        minimumMonthlyInterest,
                        maximumMonthlyInterest)}`);
        const housingTotal = textElement("p", "housing-total", "");
        housingTotal.dataset.minimumInterest = String(minimumMonthlyInterest ?? 0);
        housingTotal.dataset.maximumInterest = String(maximumMonthlyInterest ?? 0);
        row.append(heading, interest, housingTotal);
        return row;
    }

    function estimateMetric(label, value) {
        const metric = element("div", "estimate-metric");
        metric.append(textElement("span", null, label), textElement("strong", null, value));
        return metric;
    }

    function createDetails(item) {
        const detailsElement = element("details", "product-details");
        detailsElement.appendChild(textElement("summary", null, "상품 주요 내용과 주의사항 보기"));
        const body = element("div", "detail-body");

        if (item.details?.loanTarget) {
            body.appendChild(detailSection("공식 안내의 주요 대출대상", item.details.loanTarget));
        }
        if (item.eligibilityCautionText) {
            body.appendChild(detailSection("자동 판정 시 확인할 사항", item.eligibilityCautionText, true));
        }
        if (item.productCautionText
                && item.productCautionText !== item.eligibilityCautionText) {
            body.appendChild(detailSection("상품 안내", item.productCautionText, true));
        }
        if (item.officialUrl) {
            const link = textElement("a", "official-link", "공식 사이트에서 전체 조건 확인 →");
            link.href = item.officialUrl;
            link.target = "_blank";
            link.rel = "noopener noreferrer";
            body.appendChild(link);
        }
        detailsElement.appendChild(body);
        return detailsElement;
    }

    function detailSection(title, text, caution = false) {
        const section = element("section", `detail-section${caution ? " caution-box" : ""}`);
        section.append(textElement("h3", null, title), textElement("p", null, text));
        return section;
    }

    function renderTargetSummary(scenario) {
        if (!targetSummary) return;
        targetSummary.replaceChildren();
        const values = [
            scenario.desiredRegion?.name,
            scenario.housingType === "JEONSE" ? "전세" : "월세",
            scenario.contractType === "NEW" ? "신규계약" : "갱신계약",
            `보증금 ${formatWon(scenario.deposit)}`,
            scenario.housingType === "WOLSE" ? `월세 ${formatWon(scenario.monthlyRent)}` : null,
            `전용면적 ${scenario.exclusiveArea}㎡`
        ].filter(Boolean);
        values.forEach(value => targetSummary.appendChild(
                textElement("span", "target-chip", value)));
        if (calculatorMonthlyRent) {
            calculatorMonthlyRent.textContent = formatWon(scenario.monthlyRent);
        }
    }

    function renderNearestTransaction(transaction) {
        if (!nearestTransactionSection || !nearestTransactionContent) return;
        nearestTransactionSection.hidden = false;
        nearestTransactionContent.replaceChildren();

        if (!transaction) {
            nearestTransactionContent.appendChild(textElement("p", "nearest-transaction-empty",
                    "입력하신 조건과 비교할 만한 실거래 데이터가 없습니다."));
            return;
        }

        const card = element("div", "nearest-transaction-card");
        card.append(
                textElement("span", "nearest-transaction-chip",
                        `${buildingTypeLabel(transaction.buildingType)} · ${
                                transaction.housingType === "JEONSE" ? "전세" : "월세"}`),
                textElement("p", "nearest-transaction-location",
                        `${transaction.region} · 전용면적 ${transaction.exclusiveArea}㎡ · ${
                                transaction.dealYearMonth} 거래`),
                textElement("p", "nearest-transaction-price",
                        transaction.housingType === "WOLSE"
                                ? `보증금 ${formatWon(transaction.deposit)} · 월세 ${formatWon(transaction.monthlyRent)}`
                                : `전세보증금 ${formatWon(transaction.deposit)}`));
        nearestTransactionContent.appendChild(card);
        nearestTransactionContent.appendChild(textElement("p", "nearest-transaction-notice",
                "실제 국토교통부 실거래 신고 자료 중 전용면적이 가장 비슷한 1건입니다. 예측값이 아닙니다."));
    }

    function buildingTypeLabel(buildingType) {
        switch (buildingType) {
            case "APARTMENT": return "아파트";
            case "OFFICETEL": return "오피스텔";
            case "DETACHED_HOUSE": return "단독·다가구";
            case "ROW_HOUSE": return "연립·다세대";
            default: return buildingType;
        }
    }

    function initializeHousingCostCalculator() {
        if (!maintenanceFeeInput || !utilitiesInput) return;
        const stored = readStoredJson(COST_KEY) ?? {};
        if (stored.maintenanceFee != null) {
            maintenanceFeeInput.value = String(stored.maintenanceFee);
        }
        if (stored.utilities != null) {
            utilitiesInput.value = String(stored.utilities);
        }
        [maintenanceFeeInput, utilitiesInput].forEach(input => {
            input.addEventListener("input", () => {
                sessionStorage.setItem(COST_KEY, JSON.stringify({
                    maintenanceFee: optionalMoney(maintenanceFeeInput.value),
                    utilities: optionalMoney(utilitiesInput.value)
                }));
                updateMoneyPreview(input);
                updateHousingCosts();
            });
            updateMoneyPreview(input);
        });
    }

    function updateHousingCosts() {
        if (mode !== "FULL" || !currentScenario) return;
        const monthlyRent = nonNegativeMoney(currentScenario.monthlyRent);
        const maintenanceFee = nonNegativeMoney(maintenanceFeeInput?.value);
        const utilities = nonNegativeMoney(utilitiesInput?.value);
        const baseCost = monthlyRent + maintenanceFee + utilities;
        const extrasMissing = !maintenanceFeeInput?.value || !utilitiesInput?.value;

        if (housingCostNotice) {
            housingCostNotice.textContent = extrasMissing
                    ? "입력하지 않은 관리비·공과금은 월 주거비 합계에서 제외했습니다."
                    : `월세·관리비·공과금 합계는 ${formatWon(baseCost)}입니다.`;
        }

        document.querySelectorAll(".housing-total").forEach(output => {
            const minimumInterest = nonNegativeMoney(output.dataset.minimumInterest);
            const maximumInterest = nonNegativeMoney(output.dataset.maximumInterest);
            output.textContent = `예상 월 주거비 ${formatRange(
                    baseCost + minimumInterest,
                    baseCost + maximumInterest)}`;
            output.title = `월세 ${formatWon(monthlyRent)} + 관리비 ${formatWon(
                    maintenanceFee)} + 공과금 ${formatWon(utilities)} + 월 이자`;
        });
    }

    function updateMoneyPreview(input) {
        const preview = input.closest(".field")?.querySelector(".money-preview");
        if (!preview) return;
        preview.textContent = input.value === "" ? "" : formatWon(input.value);
    }

    function showLoading() {
        loading.hidden = false;
        errorState.hidden = true;
        content.hidden = true;
    }

    function showError(message) {
        loading.hidden = true;
        content.hidden = true;
        errorMessage.textContent = message;
        errorState.hidden = false;
    }

    function readStoredJson(key) {
        const raw = sessionStorage.getItem(key);
        if (!raw) return null;
        try {
            return JSON.parse(raw);
        } catch (error) {
            sessionStorage.removeItem(key);
            return null;
        }
    }

    async function responseMessage(response) {
        try {
            const payload = await response.json();
            return payload.message || payload.error || `서버 응답 오류 (${response.status})`;
        } catch (error) {
            return `서버 응답 오류 (${response.status})`;
        }
    }

    function sourceLabel(source) {
        return source === "HOUSING_FUND" ? "주택도시기금" : "민간 금융상품";
    }

    function categoryLabel(category) {
        return category === "APPLICANT" ? "신청자" : category === "TARGET_HOUSE" ? "대상주택" : category;
    }

    function statusLabel(status) {
        return status === "PASS" ? "조건 충족" : "추가 확인 필요";
    }

    function statusBadge(status) {
        return textElement("span", `status-badge status-${status.toLowerCase()}`, statusLabel(status));
    }

    function formatWon(value) {
        return `${new Intl.NumberFormat("ko-KR").format(Number(value) || 0)}원`;
    }

    function formatRange(minimum, maximum) {
        const min = Number(minimum) || 0;
        const max = Number(maximum) || 0;
        return min === max
                ? formatWon(min)
                : `${formatWon(min)} ~ ${formatWon(max)}`;
    }

    function formatRateRange(minimum, maximum) {
        const min = Number(minimum) || 0;
        const max = Number(maximum) || 0;
        return min === max
                ? `연 ${min}%`
                : `연 ${min}% ~ ${max}%`;
    }

    function allocationLabel(priority) {
        return priority === "DEPOSIT_FIRST" ? "보증금 대출 우선" : "월세금 대출 우선";
    }

    function componentDescription(components) {
        return (components ?? [])
                .filter(component => Number(component.estimatedLoanAmount) > 0)
                .map(component => `${component.componentType === "DEPOSIT" ? "보증금" : "월세금"} ${
                        formatWon(component.estimatedLoanAmount)}`)
                .join(" · ");
    }

    function optionalMoney(value) {
        return value === "" ? null : nonNegativeMoney(value);
    }

    function nonNegativeMoney(value) {
        const number = Number(value);
        return Number.isFinite(number) && number > 0 ? number : 0;
    }

    function element(tagName, className) {
        const node = document.createElement(tagName);
        if (className) node.className = className;
        return node;
    }

    function textElement(tagName, className, text) {
        const node = element(tagName, className);
        node.textContent = text ?? "";
        return node;
    }
})();
