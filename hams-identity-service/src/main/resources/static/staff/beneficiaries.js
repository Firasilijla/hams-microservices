"use strict";

const base = "/api/staff/beneficiaries";
const editor = document.querySelector("#beneficiary-editor");
const search = document.querySelector("#beneficiary-search");
const results = document.querySelector("#beneficiary-results");
const editorMessage = document.querySelector("#editor-message");
const searchMessage = document.querySelector("#search-message");
const save = editor.querySelector('[type="submit"]');
const cancel = document.querySelector("#cancel-edit");
const previous = document.querySelector("#previous-page");
const next = document.querySelector("#next-page");
let editing = null;
let csrf = null;
let query = "";
let page = 0;
let searchVersion = 0;

async function api(path, options) {
    const response = await fetch(path, { cache: "no-store", ...options });
    if (response.status === 401) location.assign("/staff/login.html");
    if (!response.ok) {
        const messages = {
            400: "Check the fields and try again.",
            401: "Please sign in again.",
            403: "You do not have permission to do this.",
            404: "This beneficiary could not be found.",
            503: "Beneficiary Service is unavailable."
        };
        throw new Error(messages[response.status] ?? "The request failed.");
    }
    return response.status === 204 ? null : response.json();
}

function resetEditor() {
    editing = null;
    editor.reset();
    editor.elements.beneficiaryCode.readOnly = false;
    document.querySelector("#editor-title").textContent = "Register a beneficiary";
    cancel.hidden = true;
}

function edit(item) {
    editing = item.id;
    for (const field of ["beneficiaryCode", "fullName", "address", "householdSize"]) {
        editor.elements[field].value = item[field];
    }
    editor.elements.beneficiaryCode.readOnly = true;
    document.querySelector("#editor-title").textContent = "Edit beneficiary";
    editorMessage.textContent = "";
    cancel.hidden = false;
    editor.elements.fullName.focus();
}

function rowFor(item) {
    const row = document.createElement("tr");
    for (const text of [item.beneficiaryCode, item.fullName, item.registrationStatus]) {
        row.insertCell().textContent = text;
    }
    const action = document.createElement("button");
    action.type = "button";
    action.className = "icon-button";
    action.textContent = "✎";
    action.title = "Edit beneficiary";
    action.setAttribute("aria-label", "Edit " + item.beneficiaryCode);
    action.addEventListener("click", () => edit(item));
    const remove = document.createElement("button");
    remove.type = "button";
    remove.className = "icon-button danger";
    remove.textContent = "🗑︎";
    remove.title = "Delete beneficiary from the active register";
    remove.setAttribute("aria-label", "Delete " + item.beneficiaryCode);
    remove.addEventListener("click", async () => {
        if (!csrf || !confirm("Remove " + item.beneficiaryCode + " from the active beneficiary register?")) return;
        remove.disabled = true;
        try {
            await api(base + "/" + item.id, {
                method: "DELETE", headers: { [csrf.headerName]: csrf.token }
            });
            if (editing === item.id) resetEditor();
            editorMessage.textContent = "Removed " + item.beneficiaryCode + " from the active register.";
            await loadPage(0);
        } catch (error) {
            searchMessage.textContent = error.message;
            remove.disabled = false;
        }
    });
    const actions = row.insertCell();
    actions.className = "staff-actions";
    actions.append(action, remove);
    return row;
}

async function loadPage(requestedPage) {
    const version = ++searchVersion;
    searchMessage.textContent = "Loading beneficiaries…";
    previous.disabled = next.disabled = true;
    try {
        const params = new URLSearchParams({ query, page: requestedPage });
        const records = await api(base + "?" + params);
        if (version !== searchVersion) return;
        page = records.page;
        results.replaceChildren(...records.items.map(rowFor));
        searchMessage.textContent = records.totalElements + " matching record(s).";
        previous.disabled = page === 0;
        next.disabled = (page + 1) * records.size >= records.totalElements;
    } catch (error) {
        if (version === searchVersion) {
            results.replaceChildren();
            searchMessage.textContent = error.message;
        }
    }
}

search.addEventListener("submit", event => {
    event.preventDefault();
    query = search.elements.query.value.trim();
    loadPage(0);
});
previous.addEventListener("click", () => loadPage(page - 1));
next.addEventListener("click", () => loadPage(page + 1));
cancel.addEventListener("click", () => {
    resetEditor();
    editorMessage.textContent = "";
});

editor.addEventListener("submit", async event => {
    event.preventDefault();
    if (!csrf) return;
    const id = editing;
    const form = new FormData(editor);
    const payload = {
        fullName: form.get("fullName").trim(),
        address: form.get("address").trim(),
        householdSize: Number(form.get("householdSize"))
    };
    if (id === null) payload.beneficiaryCode = form.get("beneficiaryCode").trim();
    save.disabled = true;
    const controls = [...editor.querySelectorAll("input, button")];
    controls.forEach(control => control.disabled = true);
    try {
        const saved = await api(id === null ? base : base + "/" + id, {
            method: id === null ? "POST" : "PUT",
            headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
            body: JSON.stringify(payload)
        });
        resetEditor();
        editorMessage.textContent = "Saved " + saved.beneficiaryCode + ".";
        query = saved.beneficiaryCode;
        search.elements.query.value = query;
        await loadPage(0);
    } catch (error) {
        editorMessage.textContent = error.message;
    } finally {
        controls.forEach(control => control.disabled = false);
    }
});

api("/api/auth/csrf").then(token => {
    csrf = token;
    save.disabled = false;
    return loadPage(0);
}).catch(error => { editorMessage.textContent = error.message; });
