(() => {
    "use strict";

    const STORAGE_KEY = "loanApplicantProfile";
    const YOUTH_POLICY_STORAGE_KEY = "youthPolicyApplicant";
    const MODE_KEY = "loanRecommendationMode";
    const form = document.getElementById("applicant-form");
    const message = document.getElementById("form-message");
    const saveStatus = document.getElementById("save-status");
    const ownedHomeList = document.getElementById("owned-home-list");
    const ownedHomeTemplate = document.getElementById("owned-home-template");

    const fields = {
        birthDate: document.getElementById("birth-date"),
        maritalStatus: document.getElementById("marital-status"),
        marriageDuration: document.getElementById("marriage-duration"),
        monthsUntilMarriage: document.getElementById("months-until-marriage"),
        marriedDualIncome: document.getElementById("married-dual-income"),
        engagedDualIncome: document.getElementById("engaged-dual-income"),
        childCount: document.getElementById("child-count"),
        youngestChildBirthDate: document.getElementById("youngest-child-birth-date"),
        householdRole: document.getElementById("household-role"),
        annualIncome: document.getElementById("annual-income"),
        employmentStatus: document.getElementById("employment-status"),
        employmentDuration: document.getElementById("employment-duration"),
        totalAsset: document.getElementById("total-asset"),
        netAsset: document.getElementById("net-asset"),
        homeCount: document.getElementById("home-count")
    };

    const sections = {
        married: document.getElementById("married-fields"),
        engaged: document.getElementById("engaged-fields"),
        youngestChild: document.getElementById("youngest-child-fields"),
        singleHead: document.getElementById("single-head-fields"),
        homeless: document.getElementById("homeless-fields"),
        employmentDuration: document.getElementById("employment-duration-fields"),
        existingLoan: document.getElementById("existing-loan-fields")
    };

    initialize();

    function initialize() {
        const today = new Date().toISOString().slice(0, 10);
        fields.birthDate.max = today;
        fields.youngestChildBirthDate.max = today;

        bindEvents();
        loadLawdCodes();
        restoreApplicant();
        updateConditionalFields();
        renderOwnedHomes(toInteger(fields.homeCount.value), collectOwnedHomes(false));
        updateAllMoneyPreviews();
    }

    function bindEvents() {
        fields.maritalStatus.addEventListener("change", updateMarriageFields);
        fields.childCount.addEventListener("input", updateChildFields);
        fields.householdRole.addEventListener("change", updateHouseholdFields);
        fields.employmentStatus.addEventListener("change", updateEmploymentFields);
        fields.homeCount.addEventListener("input", () => {
            renderOwnedHomes(toInteger(fields.homeCount.value), collectOwnedHomes(false));
            updateHouseholdFields();
        });

        form.addEventListener("change", event => {
            if (event.target.name === "singleHouseholdHead") {
                updateHouseholdFields();
            }
            if (event.target.name === "hasExistingLoan") {
                updateExistingLoanFields();
            }
        });

        form.addEventListener("input", event => {
            if (event.target.classList.contains("money-input")) {
                updateMoneyPreview(event.target);
            }
            hideMessage();
        });

        document.getElementById("recommend-applicant-only")
                .addEventListener("click", () => handleSubmit("APPLICANT_ONLY"));
        document.getElementById("continue-with-house")
                .addEventListener("click", () => handleSubmit("APPLICANT_AND_TARGET_HOUSE"));
        document.getElementById("continue-youth-policy")
                .addEventListener("click", continueToYouthPolicy);
    }

    function updateConditionalFields() {
        updateMarriageFields();
        updateChildFields();
        updateHouseholdFields();
        updateEmploymentFields();
        updateExistingLoanFields();
    }

    function updateMarriageFields() {
        const status = fields.maritalStatus.value;
        setSectionState(sections.married, status === "MARRIED");
        setSectionState(sections.engaged, status === "ENGAGED");
    }

    function updateChildFields() {
        setSectionState(sections.youngestChild, toInteger(fields.childCount.value) > 0);
    }

    function updateHouseholdFields() {
        const role = fields.householdRole.value;
        const asksSingleHead = role === "HEAD" || role === "EXPECTED_HEAD";
        setSectionState(sections.singleHead, asksSingleHead);

        const singleHead = selectedBoolean("singleHouseholdHead");
        const asksHomeless = role === "MEMBER" || (asksSingleHead && singleHead === false);
        setSectionState(sections.homeless, asksHomeless);
    }

    function updateEmploymentFields() {
        setSectionState(
                sections.employmentDuration,
                fields.employmentStatus.value === "EMPLOYED");
    }

    function updateExistingLoanFields() {
        setSectionState(sections.existingLoan, selectedBoolean("hasExistingLoan") === true);
    }

    function setSectionState(section, active) {
        section.hidden = !active;
        section.querySelectorAll("input, select").forEach(control => {
            control.disabled = !active;
            control.required = active && control.hasAttribute("data-required");
            if (!active) {
                if (control.type === "radio" || control.type === "checkbox") {
                    control.checked = false;
                } else {
                    control.value = "";
                }
            }
        });
    }

    function renderOwnedHomes(count, previousHomes = []) {
        const safeCount = Math.max(0, Math.min(10, count || 0));
        ownedHomeList.replaceChildren();

        for (let index = 0; index < safeCount; index += 1) {
            const fragment = ownedHomeTemplate.content.cloneNode(true);
            const card = fragment.querySelector(".owned-home-card");
            card.dataset.index = String(index);
            card.querySelector("h3").textContent = `보유주택 ${index + 1}`;
            card.querySelectorAll("[data-owned-home-field]").forEach(control => {
                const property = control.dataset.ownedHomeField;
                control.name = `ownedHomes[${index}].${property}`;
                if (previousHomes[index]?.[property] != null) {
                    control.value = previousHomes[index][property];
                }
                if (control.type === "date") {
                    control.max = new Date().toISOString().slice(0, 10);
                }
            });
            ownedHomeList.appendChild(fragment);
        }

        ownedHomeList.querySelectorAll(".money-input").forEach(updateMoneyPreview);
    }

    function collectOwnedHomes(strict = true) {
        return [...ownedHomeList.querySelectorAll(".owned-home-card")].map(card => {
            const value = property => card.querySelector(
                    `[data-owned-home-field="${property}"]`)?.value ?? "";
            return {
                homeType: value("homeType") || null,
                price: numberOrNull(value("price"), strict),
                purchaseDate: value("purchaseDate") || null,
                lawdCode: value("lawdCode").trim() || null
            };
        });
    }

    function validateForm() {
        hideMessage();

        if (!form.checkValidity()) {
            form.reportValidity();
            showMessage("필수 항목과 입력 형식을 확인해 주세요.");
            return false;
        }

        const totalAsset = Number(fields.totalAsset.value);
        const netAsset = Number(fields.netAsset.value);
        if (netAsset > totalAsset) {
            showMessage("순자산은 총자산보다 클 수 없습니다.", fields.netAsset);
            return false;
        }

        if (toInteger(fields.childCount.value) > 0
                && fields.youngestChildBirthDate.value < fields.birthDate.value) {
            showMessage("최연소 자녀 출생일은 신청자의 생년월일보다 빠를 수 없습니다.",
                    fields.youngestChildBirthDate);
            return false;
        }

        const ownedHomes = collectOwnedHomes();
        const allHomeless = selectedBoolean("allHouseholdMembersHomeless");
        if (allHomeless === true && ownedHomes.length > 0) {
            showMessage("보유주택이 있다면 세대원 전원 무주택으로 선택할 수 없습니다.", fields.homeCount);
            return false;
        }

        if (selectedBoolean("hasExistingLoan") === true
                && checkedValues("existingLoanTypes").length === 0) {
            showMessage("상환 중인 대출 형태를 하나 이상 선택해 주세요.", sections.existingLoan);
            return false;
        }

        return true;
    }

    function buildApplicant() {
        const maritalStatus = fields.maritalStatus.value;
        const role = fields.householdRole.value;
        const singleHead = role === "HEAD" || role === "EXPECTED_HEAD"
                ? selectedBoolean("singleHouseholdHead")
                : null;
        const ownedHomes = collectOwnedHomes();
        const explicitlyHomeless = selectedBoolean("allHouseholdMembersHomeless");
        const allHomeless = sections.homeless.hidden
                ? (singleHead === true ? ownedHomes.length === 0 : null)
                : explicitlyHomeless;

        return {
            birthDate: fields.birthDate.value,
            maritalStatus,
            marriageDurationMonths: maritalStatus === "MARRIED"
                    ? toInteger(fields.marriageDuration.value)
                    : maritalStatus === "ENGAGED"
                            ? -toInteger(fields.monthsUntilMarriage.value)
                            : null,
            householdRole: role,
            singleHouseholdHead: singleHead,
            allHouseholdMembersHomeless: allHomeless,
            annualIncome: Number(fields.annualIncome.value),
            dualIncomeHousehold: maritalStatus === "MARRIED"
                    ? fields.marriedDualIncome.value === "true"
                    : maritalStatus === "ENGAGED"
                            ? fields.engagedDualIncome.value === "true"
                            : null,
            employmentStatus: fields.employmentStatus.value,
            employmentDurationMonths: fields.employmentStatus.value === "EMPLOYED"
                    ? toInteger(fields.employmentDuration.value)
                    : null,
            totalAsset: Number(fields.totalAsset.value),
            netAsset: Number(fields.netAsset.value),
            childCount: toInteger(fields.childCount.value),
            youngestChildBirthDate: toInteger(fields.childCount.value) > 0
                    ? fields.youngestChildBirthDate.value
                    : null,
            ownedHomes,
            hasExistingLoan: selectedBoolean("hasExistingLoan"),
            existingLoanTypes: selectedBoolean("hasExistingLoan") === true
                    ? checkedValues("existingLoanTypes")
                    : []
        };
    }

    async function handleSubmit(mode) {
        if (!validateForm()) {
            return;
        }

        const applicant = buildApplicant();
        sessionStorage.setItem(STORAGE_KEY, JSON.stringify(applicant));
        sessionStorage.setItem(MODE_KEY, mode);

        if (mode === "APPLICANT_AND_TARGET_HOUSE") {
            try {
                const response = await fetch("/target-house.html", { method: "HEAD" });
                if (response.ok) {
                    window.location.assign("/target-house.html");
                    return;
                }
            } catch (error) {
                console.info("대상주택 입력 화면 연결 여부를 확인하지 못했습니다.");
            }

            if (window.location.pathname !== "/target-house.html") {
                showSaveStatus("신청자 정보 저장 완료 · 대상주택 입력 화면 연결이 필요합니다.");
            }
            return;
        }

        window.location.assign("/applicant-results.html");
    }

    function continueToYouthPolicy() {
        const savedApplicant = readStoredJson(YOUTH_POLICY_STORAGE_KEY) ?? {};
        const youthPolicyApplicant = { ...savedApplicant };

        if (fields.birthDate.value) {
            youthPolicyApplicant.birthDate = fields.birthDate.value;
        }
        if (fields.annualIncome.value !== "" && Number(fields.annualIncome.value) >= 0) {
            youthPolicyApplicant.annualIncome = Number(fields.annualIncome.value);
        }
        if (fields.maritalStatus.value === "MARRIED") {
            youthPolicyApplicant.marriageStatus = "MARRIED";
        } else if (fields.maritalStatus.value === "SINGLE"
                || fields.maritalStatus.value === "ENGAGED") {
            youthPolicyApplicant.marriageStatus = "SINGLE";
        }
        sessionStorage.setItem(YOUTH_POLICY_STORAGE_KEY, JSON.stringify(youthPolicyApplicant));
        window.location.assign("/youth-policy.html");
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

    function restoreApplicant() {
        const raw = sessionStorage.getItem(STORAGE_KEY);
        if (!raw) return;

        try {
            const applicant = JSON.parse(raw);
            setValue(fields.birthDate, applicant.birthDate);
            setValue(fields.maritalStatus, applicant.maritalStatus);
            setValue(fields.childCount, applicant.childCount ?? 0);
            setValue(fields.householdRole, applicant.householdRole);
            setValue(fields.annualIncome, applicant.annualIncome);
            setValue(fields.employmentStatus, applicant.employmentStatus);
            setValue(fields.totalAsset, applicant.totalAsset);
            setValue(fields.netAsset, applicant.netAsset);
            setValue(fields.homeCount, applicant.ownedHomes?.length ?? 0);

            updateConditionalFields();

            if (applicant.maritalStatus === "MARRIED") {
                setValue(fields.marriageDuration, applicant.marriageDurationMonths);
                setValue(fields.marriedDualIncome, String(applicant.dualIncomeHousehold));
            } else if (applicant.maritalStatus === "ENGAGED") {
                setValue(fields.monthsUntilMarriage, Math.abs(applicant.marriageDurationMonths ?? 0));
                setValue(fields.engagedDualIncome, String(applicant.dualIncomeHousehold));
            }
            setValue(fields.youngestChildBirthDate, applicant.youngestChildBirthDate);
            setRadio("singleHouseholdHead", applicant.singleHouseholdHead);
            updateHouseholdFields();
            setRadio("allHouseholdMembersHomeless", applicant.allHouseholdMembersHomeless);
            setValue(fields.employmentDuration, applicant.employmentDurationMonths);
            setRadio("hasExistingLoan", applicant.hasExistingLoan);
            updateExistingLoanFields();
            setCheckedValues("existingLoanTypes", applicant.existingLoanTypes ?? []);
            renderOwnedHomes(applicant.ownedHomes?.length ?? 0, applicant.ownedHomes ?? []);
        } catch (error) {
            console.warn("저장된 신청자 정보를 복원하지 못했습니다.", error);
            sessionStorage.removeItem(STORAGE_KEY);
        }
    }

    async function loadLawdCodes() {
        const datalist = document.getElementById("lawd-code-options");
        try {
            const response = await fetch("/api/reference-data/lawd-codes");
            if (!response.ok) return;
            const options = await response.json();
            const fragment = document.createDocumentFragment();
            options.forEach(item => {
                const option = document.createElement("option");
                option.value = item.code;
                option.label = item.label;
                fragment.appendChild(option);
            });
            datalist.replaceChildren(fragment);
        } catch (error) {
            console.info("행정구역 목록을 불러오지 못해 코드 직접 입력을 사용합니다.");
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

    function selectedBoolean(name) {
        const selected = form.querySelector(`input[name="${name}"]:checked`);
        return selected ? selected.value === "true" : null;
    }

    function checkedValues(name) {
        return [...form.querySelectorAll(`input[name="${name}"]:checked`)]
                .map(input => input.value);
    }

    function setCheckedValues(name, values) {
        const selected = new Set(values);
        form.querySelectorAll(`input[name="${name}"]`).forEach(input => {
            input.checked = selected.has(input.value);
        });
    }

    function setRadio(name, value) {
        if (value == null) return;
        const input = form.querySelector(`input[name="${name}"][value="${value}"]`);
        if (input) input.checked = true;
    }

    function setValue(input, value) {
        if (input && value != null) input.value = String(value);
    }

    function numberOrNull(value, strict) {
        if (value === "") return strict ? null : "";
        const number = Number(value);
        return Number.isFinite(number) ? number : null;
    }

    function toInteger(value) {
        const parsed = Number.parseInt(value, 10);
        return Number.isFinite(parsed) ? parsed : 0;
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
