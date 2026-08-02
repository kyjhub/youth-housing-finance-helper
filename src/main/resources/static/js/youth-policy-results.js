(() => {
    "use strict";

    const STORAGE_KEY = "youthPolicyApplicant";
    const loading = document.getElementById("policy-loading");
    const errorState = document.getElementById("policy-error");
    const errorMessage = document.getElementById("policy-error-message");
    const content = document.getElementById("policy-content");
    const resultList = document.getElementById("policy-list");
    const resultCount = document.getElementById("policy-count");
    const emptyState = document.getElementById("policy-empty");

    document.getElementById("retry-policy").addEventListener("click", loadPolicies);
    loadPolicies();

    async function loadPolicies() {
        showLoading();
        const applicant = readApplicant();
        if (!applicant) {
            showError("저장된 청년정책 신청자 정보가 없습니다. 입력 화면에서 다시 시작해 주세요.");
            return;
        }

        try {
            const response = await fetch("/api/youth-policy-recommendations", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(applicant)
            });
            if (!response.ok) throw new Error(await responseMessage(response));
            renderPolicies(await response.json());
        } catch (error) {
            console.error("청년정책 추천 요청에 실패했습니다.", error);
            showError(error.message || "잠시 후 다시 시도해 주세요.");
        }
    }

    function renderPolicies(policies) {
        resultList.replaceChildren();
        resultCount.textContent = String(policies.length);
        policies.forEach(policy => resultList.appendChild(createPolicyCard(policy)));
        loading.hidden = true;
        errorState.hidden = true;
        content.hidden = false;
        emptyState.hidden = policies.length !== 0;
        resultList.hidden = policies.length === 0;
    }

    function createPolicyCard(policy) {
        const article = element("article", "product-card policy-card");
        const main = element("div", "product-main");
        const topLine = element("div", "product-topline");
        topLine.append(
                textElement("span", "policy-category", policy.category || "청년 주거정책"),
                textElement("span", "source-label", policy.providerName || "제공기관 확인 필요"));

        const heading = element("div", "policy-heading");
        heading.appendChild(textElement("h2", null, policy.name));
        if (policy.description) heading.appendChild(textElement("p", null, policy.description));
        main.append(topLine, heading);

        if (policy.supportDetails) {
            main.appendChild(infoSection("지원 내용", policy.supportDetails));
        }
        const supportScale = supportScaleText(policy.supportScale);
        if (supportScale) main.appendChild(infoSection("지원 규모", supportScale));
        const qualification = qualificationText(policy.eligibility);
        if (qualification) main.appendChild(infoSection("주요 신청자격", qualification));
        if (policy.eligibility?.additionalConditions) {
            main.appendChild(infoSection("추가 신청자격", policy.eligibility.additionalConditions));
        }
        if (policy.eligibility?.exclusionConditions) {
            main.appendChild(infoSection("참여 제한", policy.eligibility.exclusionConditions));
        }
        if (policy.application?.period || policy.application?.method) {
            main.appendChild(infoSection("신청 안내", [
                policy.application.period && `신청기간: ${policy.application.period}`,
                policy.application.method && `신청방법: ${policy.application.method}`,
                policy.application.screeningMethod && `심사방법: ${policy.application.screeningMethod}`
            ].filter(Boolean).join("\n")));
        }

        const links = uniqueLinks(policy);
        if (links.length) {
            const linkArea = element("div", "policy-links");
            links.forEach((url, index) => {
                const link = textElement("a", "button secondary outlined",
                        index === 0 ? "공식 안내 확인" : `참고 링크 ${index + 1}`);
                link.href = url;
                link.target = "_blank";
                link.rel = "noopener noreferrer";
                linkArea.appendChild(link);
            });
            main.appendChild(linkArea);
        }
        article.appendChild(main);
        return article;
    }

    function qualificationText(eligibility) {
        if (!eligibility) return "";
        const values = [];
        if (eligibility.minimumAge != null || eligibility.maximumAge != null) {
            const minimum = eligibility.minimumAge == null ? "제한 없음" : `만 ${eligibility.minimumAge}세`;
            const maximum = eligibility.maximumAge == null ? "제한 없음" : `만 ${eligibility.maximumAge}세`;
            values.push(`연령: ${minimum} ~ ${maximum}`);
        }
        if (eligibility.minimumAnnualIncome != null || eligibility.maximumAnnualIncome != null) {
            const minimum = eligibility.minimumAnnualIncome == null
                    ? "제한 없음" : formatWon(eligibility.minimumAnnualIncome);
            const maximum = eligibility.maximumAnnualIncome == null
                    ? "제한 없음" : formatWon(eligibility.maximumAnnualIncome);
            values.push(`연소득: ${minimum} ~ ${maximum}`);
        }
        return values.join("\n");
    }

    function supportScaleText(supportScale) {
        if (!supportScale) return "";
        const values = [];
        if (supportScale.count != null) {
            values.push(`지원 인원: ${Number(supportScale.count).toLocaleString("ko-KR")}명`);
        }
        if (supportScale.limited != null) {
            values.push(`지원 규모 제한: ${supportScale.limited ? "있음" : "없음"}`);
        }
        if (supportScale.firstComeFirstServed != null) {
            values.push(`선착순 여부: ${supportScale.firstComeFirstServed ? "선착순" : "선착순 아님"}`);
        }
        return values.join("\n");
    }

    function uniqueLinks(policy) {
        return [...new Set([
            policy.application?.url,
            ...(policy.referenceUrls ?? [])
        ].filter(url => typeof url === "string" && /^https?:\/\//i.test(url)))];
    }

    function infoSection(title, value) {
        const section = element("section", "policy-info");
        section.append(
                textElement("h3", null, title),
                textElement("p", null, value));
        return section;
    }

    function showLoading() {
        loading.hidden = false;
        errorState.hidden = true;
        content.hidden = true;
    }

    function showError(message) {
        loading.hidden = true;
        content.hidden = true;
        errorState.hidden = false;
        errorMessage.textContent = message;
    }

    function readApplicant() {
        const raw = sessionStorage.getItem(STORAGE_KEY);
        if (!raw) return null;
        try {
            return JSON.parse(raw);
        } catch (error) {
            sessionStorage.removeItem(STORAGE_KEY);
            return null;
        }
    }

    async function responseMessage(response) {
        try {
            const body = await response.json();
            return body.detail || body.message || body.error || `요청 실패 (${response.status})`;
        } catch (error) {
            return `요청 실패 (${response.status})`;
        }
    }

    function formatWon(value) {
        return `${Number(value).toLocaleString("ko-KR")}원`;
    }

    function element(tagName, className) {
        const node = document.createElement(tagName);
        if (className) node.className = className;
        return node;
    }

    function textElement(tagName, className, value) {
        const node = element(tagName, className);
        node.textContent = value ?? "";
        return node;
    }
})();
