(() => {
    "use strict";

    const APPLICANT_KEY = "loanApplicantProfile";
    const SCENARIO_KEY = "loanApplicationScenario";
    const MODE_KEY = "loanRecommendationMode";

    const form = document.getElementById("target-house-form");
    const fieldset = document.getElementById("target-house-fields");
    const gate = document.getElementById("applicant-gate");
    const message = document.getElementById("form-message");
    const saveStatus = document.getElementById("save-status");
    const fields = {
        contractType: document.getElementById("contract-type"),
        housingType: document.getElementById("housing-type"),
        depositIncreaseAmount: document.getElementById("deposit-increase-amount"),
        deposit: document.getElementById("deposit"),
        monthlyRent: document.getElementById("monthly-rent"),
        requestedLoanAmount: document.getElementById("requested-loan-amount"),
        targetHouseType: document.getElementById("target-house-type"),
        urbanAreaStatus: document.getElementById("urban-area-status"),
        exclusiveArea: document.getElementById("exclusive-area"),
        regionSearch: document.getElementById("desired-region-search"),
        regionCode: document.getElementById("desired-region-code")
    };
    const sections = {
        renewal: document.getElementById("renewal-fields"),
        monthlyRent: document.getElementById("monthly-rent-fields")
    };
    const regionResults = document.getElementById("region-results");
    const selectedRegion = document.getElementById("selected-region");

    let selectedRegionValue = null;
    let searchTimer = null;
    let searchController = null;
    let activeRegionIndex = -1;

    initialize();

    function initialize() {
        bindEvents();

        if (!sessionStorage.getItem(APPLICANT_KEY)) {
            gate.hidden = false;
            fieldset.disabled = true;
            return;
        }

        gate.hidden = true;
        fieldset.disabled = false;
        restoreScenario();
        updateConditionalFields();
        updateAllMoneyPreviews();
    }

    function bindEvents() {
        fields.contractType.addEventListener("change", updateContractFields);
        fields.housingType.addEventListener("change", updateHousingFields);
        form.addEventListener("input", event => {
            hideMessage();
            if (event.target.classList.contains("money-input")) {
                updateMoneyPreview(event.target);
            }
        });

        fields.regionSearch.addEventListener("input", handleRegionInput);
        fields.regionSearch.addEventListener("keydown", handleRegionKeydown);
        fields.regionSearch.addEventListener("blur", () => {
            window.setTimeout(closeRegionResults, 150);
        });

        document.getElementById("back-to-applicant")
                .addEventListener("click", () => window.location.assign("/"));
        document.getElementById("recommend-with-house")
                .addEventListener("click", handleSubmit);
    }

    function updateConditionalFields() {
        updateContractFields();
        updateHousingFields();
    }

    function updateContractFields() {
        setSectionState(sections.renewal, fields.contractType.value === "RENEWAL");
    }

    function updateHousingFields() {
        setSectionState(sections.monthlyRent, fields.housingType.value === "WOLSE");
    }

    function setSectionState(section, active) {
        section.hidden = !active;
        section.querySelectorAll("input, select").forEach(control => {
            control.disabled = !active;
            control.required = active && control.hasAttribute("data-required");
            if (!active) control.value = "";
        });
    }

    function handleRegionInput() {
        clearSelectedRegion();
        const query = fields.regionSearch.value.trim();
        window.clearTimeout(searchTimer);

        if (query.length < 2) {
            closeRegionResults();
            return;
        }

        searchTimer = window.setTimeout(() => searchRegions(query), 250);
    }

    async function searchRegions(query) {
        if (searchController) searchController.abort();
        searchController = new AbortController();

        try {
            const parameters = new URLSearchParams({ query });
            const response = await fetch(`/api/reference-data/legal-dong-codes?${parameters}`, {
                signal: searchController.signal
            });
            if (!response.ok) throw new Error(`법정동 검색 실패: ${response.status}`);
            renderRegionResults(await response.json());
        } catch (error) {
            if (error.name === "AbortError") return;
            renderRegionError();
        }
    }

    function renderRegionResults(regions) {
        regionResults.replaceChildren();
        activeRegionIndex = -1;

        if (regions.length === 0) {
            const empty = document.createElement("p");
            empty.className = "search-empty";
            empty.textContent = "검색 결과가 없습니다.";
            regionResults.appendChild(empty);
        } else {
            regions.forEach(region => {
                const button = document.createElement("button");
                button.type = "button";
                button.className = "region-option";
                button.setAttribute("role", "option");

                const name = document.createElement("strong");
                name.textContent = region.name;
                const code = document.createElement("span");
                code.textContent = region.code;
                button.append(name, code);
                button.addEventListener("mousedown", event => event.preventDefault());
                button.addEventListener("click", () => selectRegion(region));
                regionResults.appendChild(button);
            });
        }

        regionResults.hidden = false;
        fields.regionSearch.setAttribute("aria-expanded", "true");
    }

    function renderRegionError() {
        regionResults.replaceChildren();
        const error = document.createElement("p");
        error.className = "search-empty";
        error.textContent = "지역 목록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.";
        regionResults.appendChild(error);
        regionResults.hidden = false;
        fields.regionSearch.setAttribute("aria-expanded", "true");
    }

    function handleRegionKeydown(event) {
        if (regionResults.hidden) return;
        const options = [...regionResults.querySelectorAll(".region-option")];
        if (options.length === 0) return;

        if (event.key === "ArrowDown" || event.key === "ArrowUp") {
            event.preventDefault();
            activeRegionIndex += event.key === "ArrowDown" ? 1 : -1;
            activeRegionIndex = (activeRegionIndex + options.length) % options.length;
            options.forEach((option, index) => option.classList.toggle(
                    "active", index === activeRegionIndex));
            options[activeRegionIndex].scrollIntoView({ block: "nearest" });
        } else if (event.key === "Enter" && activeRegionIndex >= 0) {
            event.preventDefault();
            options[activeRegionIndex].click();
        } else if (event.key === "Escape") {
            closeRegionResults();
        }
    }

    function selectRegion(region) {
        selectedRegionValue = { code: region.code, name: region.name };
        fields.regionCode.value = region.code;
        fields.regionSearch.value = region.name;
        selectedRegion.textContent = `선택됨 · ${region.name} (${region.code})`;
        selectedRegion.hidden = false;
        closeRegionResults();
        hideMessage();
    }

    function clearSelectedRegion() {
        selectedRegionValue = null;
        fields.regionCode.value = "";
        selectedRegion.hidden = true;
        selectedRegion.textContent = "";
    }

    function closeRegionResults() {
        regionResults.hidden = true;
        fields.regionSearch.setAttribute("aria-expanded", "false");
        activeRegionIndex = -1;
    }

    function validateForm() {
        hideMessage();

        if (!form.checkValidity()) {
            form.reportValidity();
            showMessage("필수 항목과 입력 형식을 확인해 주세요.");
            return false;
        }

        if (!selectedRegionValue || !fields.regionCode.value) {
            showMessage("검색 결과에서 대상주택 소재지를 선택해 주세요.", fields.regionSearch);
            return false;
        }

        if (fields.contractType.value === "RENEWAL"
                && Number(fields.depositIncreaseAmount.value) > Number(fields.deposit.value)) {
            showMessage("보증금 증가액은 갱신 후 전체 임차보증금을 초과할 수 없습니다.",
                    fields.depositIncreaseAmount);
            return false;
        }

        return true;
    }

    function buildScenario() {
        return {
            contractType: fields.contractType.value,
            housingType: fields.housingType.value,
            targetHouseType: fields.targetHouseType.value,
            desiredRegion: { ...selectedRegionValue },
            targetHouseUrbanAreaStatus: fields.urbanAreaStatus.value,
            deposit: Number(fields.deposit.value),
            depositIncreaseAmount: fields.contractType.value === "RENEWAL"
                    ? Number(fields.depositIncreaseAmount.value)
                    : null,
            monthlyRent: fields.housingType.value === "WOLSE"
                    ? Number(fields.monthlyRent.value)
                    : 0,
            exclusiveArea: Number(fields.exclusiveArea.value),
            requestedLoanAmount: Number(fields.requestedLoanAmount.value)
        };
    }

    function handleSubmit() {
        if (!validateForm()) return;

        const applicant = JSON.parse(sessionStorage.getItem(APPLICANT_KEY));
        const applicationScenario = buildScenario();
        sessionStorage.setItem(SCENARIO_KEY, JSON.stringify(applicationScenario));
        sessionStorage.setItem(MODE_KEY, "APPLICANT_AND_TARGET_HOUSE");

        window.location.assign("/loan-results.html");
    }

    function restoreScenario() {
        const raw = sessionStorage.getItem(SCENARIO_KEY);
        if (!raw) return;

        try {
            const scenario = JSON.parse(raw);
            setValue(fields.contractType, scenario.contractType);
            setValue(fields.housingType, scenario.housingType);
            updateConditionalFields();
            setValue(fields.depositIncreaseAmount, scenario.depositIncreaseAmount);
            setValue(fields.deposit, scenario.deposit);
            if (scenario.housingType === "WOLSE") {
                setValue(fields.monthlyRent, scenario.monthlyRent);
            }
            setValue(fields.requestedLoanAmount, scenario.requestedLoanAmount);
            setValue(fields.targetHouseType, scenario.targetHouseType);
            setValue(fields.urbanAreaStatus, scenario.targetHouseUrbanAreaStatus);
            setValue(fields.exclusiveArea, scenario.exclusiveArea);
            if (scenario.desiredRegion?.code && scenario.desiredRegion?.name) {
                selectRegion(scenario.desiredRegion);
            }
        } catch (error) {
            console.warn("저장된 대상주택 정보를 복원하지 못했습니다.", error);
            sessionStorage.removeItem(SCENARIO_KEY);
        }
    }

    function updateAllMoneyPreviews() {
        form.querySelectorAll(".money-input").forEach(updateMoneyPreview);
    }

    function updateMoneyPreview(input) {
        const preview = input.closest(".field")?.querySelector(".money-preview");
        if (!preview) return;
        const amount = Number(input.value);
        preview.textContent = Number.isFinite(amount) && input.value !== ""
                ? `${new Intl.NumberFormat("ko-KR").format(amount)}원`
                : "";
    }

    function setValue(input, value) {
        if (input && value != null) input.value = String(value);
    }

    function showMessage(text, focusTarget) {
        message.textContent = text;
        message.hidden = false;
        message.scrollIntoView({ behavior: "smooth", block: "center" });
        if (focusTarget instanceof HTMLElement) focusTarget.focus();
    }

    function hideMessage() {
        message.hidden = true;
        message.textContent = "";
    }

    function showSaveStatus(text) {
        saveStatus.textContent = text;
        saveStatus.hidden = false;
    }
})();
