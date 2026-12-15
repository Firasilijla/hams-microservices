"use strict";

const beneficiaryForm = document.querySelector("#beneficiary-form");
const distributionForm = document.querySelector("#distribution-form");
const lookupForm = document.querySelector("#lookup-form");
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

const today = new Date();
const localDate = [
    today.getFullYear(),
    String(today.getMonth() + 1).padStart(2, "0"),
    String(today.getDate()).padStart(2, "0")
].join("-");
distributionForm.elements.namedItem("distributionDate").value = localDate;

function showResult(text, tone, data = null) {
    message.textContent = text;
    message.className = tone;
    record.replaceChildren();
    record.hidden = data === null;
    rawResponse.hidden = data === null;
    rawResponse.open = false;
    jsonOutput.textContent = data === null ? "" : JSON.stringify(data, null, 2);

    if (data !== null) {
        for (const [field, value] of Object.entries(data)) {
            const term = document.createElement("dt");
            const description = document.createElement("dd");
            term.textContent = fieldLabels[field] ?? field;
            description.textContent = value == null ? "—" : String(value);
            record.append(term, description);
        }
    }
}

function explainError(response, data) {
    if (data && typeof data.detail === "string") {
        return data.detail;
    }
    if (response.status === 404) {
        return "No matching record was found.";
    }
    if (response.status === 400) {
        return "Check the form fields and try again.";
    }
    if (response.status === 503) {
        return "A required service is unavailable. Try again shortly.";
    }
    return "The request failed. Check the service logs for details.";
}

async function sendRequest(form, path, options = {}) {
    const button = form.querySelector('button[type="submit"]');
    button.disabled = true;
    showResult("Sending request…", "");

    try {
        const response = await fetch(path, {
            headers: {
                Accept: "application/json",
                ...(options.body ? { "Content-Type": "application/json" } : {})
            },
            ...options
        });

        const body = await response.text();
        let data = null;
        if (body) {
            try {
                data = JSON.parse(body);
            } catch {
                data = null;
            }
        }

        if (!response.ok) {
            showResult(`HTTP ${response.status} — ${explainError(response, data)}`, "error");
            return;
        }

        const status = response.status === 201 ? "Created" : "OK";
        showResult(`HTTP ${response.status} ${status}`, "success", data);
        return data;
    } catch {
        showResult("Could not reach the HAMS gateway. Check the connection.", "error");
    } finally {
        button.disabled = false;
        resultPanel.scrollIntoView({ block: "nearest" });
    }
}

beneficiaryForm.addEventListener("submit", async function (event) {
    event.preventDefault();
    const values = new FormData(beneficiaryForm);
    const saved = await sendRequest(beneficiaryForm, "/api/beneficiaries", {
        method: "POST",
        body: JSON.stringify({
            beneficiaryCode: values.get("beneficiaryCode").trim(),
            fullName: values.get("fullName").trim(),
            address: values.get("address").trim(),
            householdSize: Number(values.get("householdSize"))
        })
    });

    if (saved?.id != null) {
        distributionForm.elements.namedItem("beneficiaryId").value = saved.id;
        lookupForm.elements.namedItem("recordType").value = "beneficiaries";
        lookupForm.elements.namedItem("id").value = saved.id;
    }
});

distributionForm.addEventListener("submit", async function (event) {
    event.preventDefault();
    const values = new FormData(distributionForm);
    const saved = await sendRequest(distributionForm, "/api/distributions", {
        method: "POST",
        body: JSON.stringify({
            distributionCode: values.get("distributionCode").trim(),
            beneficiaryId: Number(values.get("beneficiaryId")),
            programId: Number(values.get("programId")),
            assistanceType: values.get("assistanceType").trim(),
            quantity: Number(values.get("quantity")),
            unit: values.get("unit").trim() || null,
            distributionDate: values.get("distributionDate")
        })
    });

    if (saved?.id != null) {
        lookupForm.elements.namedItem("recordType").value = "distributions";
        lookupForm.elements.namedItem("id").value = saved.id;
    }
});

lookupForm.addEventListener("submit", function (event) {
    event.preventDefault();
    const values = new FormData(lookupForm);
    const path = `/api/${values.get("recordType")}/${encodeURIComponent(values.get("id"))}`;
    sendRequest(lookupForm, path, { method: "GET" });
});