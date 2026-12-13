"use strict";

const beneficiaryForm = document.querySelector("#beneficiary-form");
const distributionForm = document.querySelector("#distribution-form");
const lookupForm = document.querySelector("#lookup-form");

const menuLinks = document.querySelectorAll(".function-menu a");
const panels = document.querySelectorAll(".function-panel");

const resultPanel = document.querySelector("#result");
const message = document.querySelector("#message");
const record = document.querySelector("#record");
const rawResponse = document.querySelector("#raw-response");
const jsonOutput = document.querySelector("#json-output");

const fieldLabels = {
    id: "Record ID",
    beneficiaryCode: "Beneficiary code",
    fullName: "Full name",
    address: "Address",
    householdSize: "Household size",
    registrationStatus: "Registration status",
    distributionCode: "Distribution code",
    beneficiaryId: "Beneficiary ID",
    programId: "Program ID",
    assistanceType: "Assistance type",
    quantity: "Quantity",
    unit: "Unit",
    distributionDate: "Distribution date",
    status: "Status"
};

function showSelectedFunction() {
    const requestedId = window.location.hash.slice(1);
    const selectedPanel = [...panels].find(panel => panel.id === requestedId);
    const activeId = selectedPanel?.id ?? "register-beneficiary";

    for (const panel of panels) {
        panel.hidden = panel.id !== activeId;
    }

    for (const link of menuLinks) {
        if (link.hash === `#${activeId}`) {
            link.setAttribute("aria-current", "location");
        } else {
            link.removeAttribute("aria-current");
        }
    }
}

window.addEventListener("hashchange", showSelectedFunction);
showSelectedFunction();

const today = new Date();
distributionForm.elements.namedItem("distributionDate").value = [
    today.getFullYear(),
    String(today.getMonth() + 1).padStart(2, "0"),
    String(today.getDate()).padStart(2, "0")
].join("-");

function showResult(text, tone, data = null) {
    message.textContent = text;
    message.className = tone;

    record.replaceChildren();
    record.hidden = data === null;
    rawResponse.hidden = data === null;
    rawResponse.open = false;
    jsonOutput.textContent = data === null ? "" : JSON.stringify(data, null, 2);

    if (data === null) {
        return;
    }

    for (const [field, value] of Object.entries(data)) {
        const term = document.createElement("dt");
        const description = document.createElement("dd");

        term.textContent = fieldLabels[field] ?? field;
        description.textContent = value == null ? "—" : String(value);
        record.append(term, description);
    }
}

function explainError(status, data) {
    if (typeof data?.detail === "string") {
        return data.detail;
    }

    switch (status) {
        case 400:
            return "Check the form fields and try again.";
        case 404:
            return "No matching record was found.";
        case 503:
            return "A required service is unavailable. Try again shortly.";
        default:
            return "The request failed. Check the service logs for details.";
    }
}

async function sendRequest(form, path, method = "GET", payload = null) {
    const submitButton = form.querySelector('button[type="submit"]');
    submitButton.disabled = true;
    showResult("Sending request…", "");

    const options = {
        method,
        headers: { Accept: "application/json" }
    };

    if (payload !== null) {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(payload);
    }

    try {
        const response = await fetch(path, options);
        const data = await response.json().catch(() => null);

        if (!response.ok) {
            showResult(
                `HTTP ${response.status} — ${explainError(response.status, data)}`,
                "error"
            );
            return null;
        }

        const status = response.status === 201 ? "Created" : "OK";
        showResult(`HTTP ${response.status} ${status}`, "success", data);
        return data;
    } catch {
        showResult("Could not reach the HAMS gateway. Check the connection.", "error");
        return null;
    } finally {
        submitButton.disabled = false;
        resultPanel.scrollIntoView({ block: "nearest" });
    }
}

function prepareLookup(recordType, id) {
    lookupForm.elements.namedItem("recordType").value = recordType;
    lookupForm.elements.namedItem("id").value = id;
}

beneficiaryForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const values = new FormData(beneficiaryForm);

    const saved = await sendRequest(beneficiaryForm, "/api/beneficiaries", "POST", {
        beneficiaryCode: values.get("beneficiaryCode").trim(),
        fullName: values.get("fullName").trim(),
        address: values.get("address").trim(),
        householdSize: Number(values.get("householdSize"))
    });

    if (saved?.id != null) {
        distributionForm.elements.namedItem("beneficiaryId").value = saved.id;
        prepareLookup("beneficiaries", saved.id);
    }
});

distributionForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const values = new FormData(distributionForm);

    const saved = await sendRequest(distributionForm, "/api/distributions", "POST", {
        distributionCode: values.get("distributionCode").trim(),
        beneficiaryId: Number(values.get("beneficiaryId")),
        programId: Number(values.get("programId")),
        assistanceType: values.get("assistanceType").trim(),
        quantity: Number(values.get("quantity")),
        unit: values.get("unit").trim() || null,
        distributionDate: values.get("distributionDate")
    });

    if (saved?.id != null) {
        prepareLookup("distributions", saved.id);
    }
});

lookupForm.addEventListener("submit", (event) => {
    event.preventDefault();
    const values = new FormData(lookupForm);
    const recordType = values.get("recordType");
    const id = encodeURIComponent(values.get("id"));

    sendRequest(lookupForm, `/api/${recordType}/${id}`);
});