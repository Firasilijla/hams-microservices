"use strict";

const base = "/api/staff/programs";
const editor = document.querySelector("#program-editor");
const search = document.querySelector("#program-search");
const message = document.querySelector("#program-editor-message");
const directoryMessage = document.querySelector("#program-search-message");
const save = editor.querySelector('[type="submit"]');
const cancel = document.querySelector("#cancel-program-edit");
const previous = document.querySelector("#previous-program-page");
const next = document.querySelector("#next-program-page");
const fields = ["programName", "assistanceType", "description", "eligibilityCriteria",
    "startDate", "endDate", "budget"];
let csrf, editing = null, page = 0, query = "", version = 0;

async function request(path, options) {
    const response = await fetch(path, { cache: "no-store", ...options });
    if (response.status === 401) location.assign("/staff/login.html");
    if (!response.ok) {
        const messages = { 400: "Check the form fields and dates.",
            403: "You do not have permission for this action.", 404: "Program was not found.",
            409: "This program code is already in use.", 503: "Program Service is unavailable." };
        throw new Error(messages[response.status] ?? "The request failed.");
    }
    return response.status === 204 ? null : response.json();
}

function showMessage(element, text, tone = "") {
    element.textContent = text;
    element.className = tone;
}

function action(icon, label, callback, danger = false) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = danger ? "icon-button danger" : "icon-button";
    button.textContent = icon;
    button.title = label;
    button.setAttribute("aria-label", label);
    button.addEventListener("click", callback);
    return button;
}

function reset() {
    editing = null;
    editor.reset();
    editor.elements.programCode.readOnly = false;
    document.querySelector("#program-status-field").hidden = cancel.hidden = true;
    document.querySelector("#program-editor-title").textContent = "Add a program";
}

function edit(program) {
    editing = program.id;
    for (const key of ["programCode", ...fields, "status"]) {
        editor.elements[key].value = program[key] ?? "";
    }
    editor.elements.programCode.readOnly = true;
    document.querySelector("#program-status-field").hidden = cancel.hidden = false;
    document.querySelector("#program-editor-title").textContent = "Edit program";
    showMessage(message, "");
    editor.elements.programName.focus();
}

function view(program) {
    const list = document.querySelector("#program-details-fields");
    const entries = [
        ["Program code", program.programCode], ["Name", program.programName],
        ["Assistance type", program.assistanceType], ["Description", program.description],
        ["Eligibility criteria", program.eligibilityCriteria], ["Start date", program.startDate],
        ["End date", program.endDate], ["Budget", program.budget], ["Status", program.status]
    ];
    list.replaceChildren();
    for (const [label, value] of entries) {
        const term = document.createElement("dt");
        const detail = document.createElement("dd");
        term.textContent = label;
        detail.textContent = value ?? "—";
        list.append(term, detail);
    }
    document.querySelector("#program-details").showModal();
}

async function archive(program) {
    if (!csrf || !confirm("Remove " + program.programCode + " from the program directory?")) return;
    try {
        await request(base + "/" + program.id, { method: "DELETE", headers: { [csrf.headerName]: csrf.token } });
        if (editing === program.id) reset();
        showMessage(message, "Archived " + program.programCode + ".", "success");
        await load(0);
    } catch (error) {
        showMessage(directoryMessage, error.message, "error");
    }
}

function row(program) {
    const entry = document.createElement("tr");
    for (const value of [program.programCode, program.programName, program.assistanceType, program.status]) {
        entry.insertCell().textContent = value;
    }
    const actions = entry.insertCell();
    actions.className = "staff-actions";
    actions.append(action("ⓘ", "View " + program.programCode, () => view(program)),
        action("✎", "Edit " + program.programCode, () => edit(program)),
        action("🗑︎", "Delete " + program.programCode, () => archive(program), true));
    return entry;
}

async function load(requestedPage) {
    const requestVersion = ++version;
    previous.disabled = next.disabled = true;
    showMessage(directoryMessage, "Loading programs…");
    try {
        const data = await request(base + "?" + new URLSearchParams({ query, page: requestedPage }));
        if (requestVersion !== version) return;
        page = data.page;
        document.querySelector("#program-results").replaceChildren(...data.items.map(row));
        showMessage(directoryMessage, data.totalElements + " matching program(s).");
        previous.disabled = page === 0;
        next.disabled = page + 1 >= data.totalPages;
    } catch (error) {
        if (requestVersion === version) showMessage(directoryMessage, error.message, "error");
    }
}

search.addEventListener("submit", event => {
    event.preventDefault();
    query = search.elements.query.value.trim();
    load(0);
});
previous.addEventListener("click", () => load(page - 1));
next.addEventListener("click", () => load(page + 1));
cancel.addEventListener("click", () => { reset(); showMessage(message, ""); });

editor.addEventListener("submit", async event => {
    event.preventDefault();
    if (!csrf) return;
    const form = new FormData(editor);
    const id = editing;
    const details = Object.fromEntries(fields.map(key => [key, form.get(key).trim() || null]));
    if (details.budget !== null) details.budget = Number(details.budget);
    const body = id === null ? { programCode: form.get("programCode").trim(), details }
        : { details, status: form.get("status") };
    save.disabled = true;
    try {
        const result = await request(id === null ? base : base + "/" + id, {
            method: id === null ? "POST" : "PUT",
            headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
            body: JSON.stringify(body)
        });
        reset();
        showMessage(message, "Saved " + result.programCode + ".", "success");
        query = search.elements.query.value = result.programCode;
        await load(0);
    } catch (error) {
        showMessage(message, error.message, "error");
    } finally {
        save.disabled = false;
    }
});

request("/api/auth/csrf").then(token => {
    csrf = token;
    save.disabled = false;
    return load(0);
}).catch(error => showMessage(message, error.message, "error"));
