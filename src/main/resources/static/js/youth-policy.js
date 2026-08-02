(() => {
    "use strict";

    const STORAGE_KEY = "youthPolicyApplicant";
    const form = document.getElementById("youth-policy-form");
    const message = document.getElementById("form-message");
    const birthDate = document.getElementById("policy-birth-date");
    const annualIncome = document.getElementById("policy-annual-income");
    const incomePreview = document.getElementById("policy-income-preview");
    const region = document.getElementById("policy-region");

    initialize();

    annualIncome.addEventListener("input", updateIncomePreview);
    form.addEventListener("input", () => message.hidden = true);
    form.addEventListener("submit", event => {
        event.preventDefault();
        if (!form.checkValidity()) {
            form.reportValidity();
            message.textContent = "필수 항목과 입력 형식을 확인해 주세요.";
            message.hidden = false;
            return;
        }

        const applicant = Object.fromEntries(new FormData(form).entries());
        applicant.annualIncome = Number(applicant.annualIncome);
        sessionStorage.setItem(STORAGE_KEY, JSON.stringify(applicant));
        window.location.assign("/youth-policy-results.html");
    });

    async function initialize() {
        birthDate.max = new Date().toISOString().slice(0, 10);
        await loadRegions();
        restoreApplicant();
        updateIncomePreview();
    }

    async function loadRegions() {
        try {
            const response = await fetch("/api/reference-data/lawd-codes");
            if (!response.ok) throw new Error(`지역 목록 요청 실패 (${response.status})`);

            const options = await response.json();
            const fragment = document.createDocumentFragment();
            const placeholder = document.createElement("option");
            placeholder.value = "";
            placeholder.textContent = "선택해 주세요";
            fragment.appendChild(placeholder);

            options.forEach(item => {
                const option = document.createElement("option");
                option.value = item.code;
                option.textContent = `${item.label} · ${item.code}`;
                fragment.appendChild(option);
            });
            region.replaceChildren(fragment);
            region.disabled = false;
        } catch (error) {
            console.error("법정 시군구 목록을 불러오지 못했습니다.", error);
            region.replaceChildren();
            const option = document.createElement("option");
            option.value = "";
            option.textContent = "지역 목록을 불러오지 못했습니다";
            region.appendChild(option);
            message.textContent = "거주지역 목록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.";
            message.hidden = false;
        }
    }

    function restoreApplicant() {
        const raw = sessionStorage.getItem(STORAGE_KEY);
        if (!raw) return;
        try {
            const applicant = JSON.parse(raw);
            Object.entries(applicant).forEach(([name, value]) => {
                const control = form.elements.namedItem(name);
                if (control && value != null) control.value = String(value);
            });
        } catch (error) {
            sessionStorage.removeItem(STORAGE_KEY);
        }
    }

    function updateIncomePreview() {
        incomePreview.textContent = annualIncome.value === ""
                ? ""
                : `${Number(annualIncome.value).toLocaleString("ko-KR")}원`;
    }
})();
