"use strict";

const base = "/api/staff/distributions";
const form = document.querySelector("#staff-distribution-form");
const programSearch = document.querySelector("#distribution-program-search");
const programs = document.querySelector("#distribution-program-message");
const history = document.querySelector("#distribution-history");
const historyMessage = document.querySelector("#distribution-history-message");
const formMessage = document.querySelector("#distribution-form-message");
const previous = document.querySelector("#previous-distributions");
const next = document.querySelector("#next-distributions");
const save = form.querySelector('[type="submit"]');
const statusDialog = document.querySelector("#distribution-status-dialog");
const statusForm = document.querySelector("#distribution-status-form");
const statusMessage = document.querySelector("#distribution-status-message");
const statusSave = statusForm.querySelector('[type="submit"]');
const statusCancel = document.querySelector("#cancel-distribution-status");
const listForm = document.querySelector("#distribution-list-form");
const listSave = listForm.querySelector('[type="submit"]');
const memberIds = new Set();
const listMessage = document.querySelector("#distribution-list-message");
const recentLists = document.querySelector("#recent-distribution-lists");
const listDetails = document.querySelector("#distribution-list-details");
const savedMembers = document.querySelector("#saved-distribution-list-members");
const eligibilityMessage = document.querySelector("#eligibility-message");
const approveList = document.querySelector("#approve-distribution-list");
const deliveryDialog = document.querySelector("#list-delivery-dialog");
const deliveryForm = document.querySelector("#list-delivery-form");
const deliverySave = deliveryForm.querySelector('[type="submit"]');
const deliveryCancel = document.querySelector("#cancel-list-delivery");
const deliveryError = document.querySelector("#list-delivery-error");
const listPath = base + "/lists";
let detailVersion = 0;
let displayedList;
let reviewBusy = false;
let csrf, historyId, historyPage = 0, historyVersion = 0, programVersion = 0;

function show(element, message, tone = "") {
    element.textContent = message;
    element.className = tone;
}

async function api(url, options = {}) {
    const response = await fetch(url, { cache: "no-store", ...options });
    if (response.status === 401) location.assign("/staff/login.html");
    if (!response.ok) {
        const body = await response.json().catch(() => null);
        const fallback = { 400: "Check the form fields.", 403: "This action is not permitted.",
            404: "The program or beneficiary could not be found.", 409: "This distribution code is already in use.",
            503: "A required service is unavailable." };
        throw new Error(body?.detail ?? fallback[response.status] ?? "The request failed.");
    }
    return response.json();
}

async function loadPrograms(query = "") {
    const version = ++programVersion;
    const select = form.elements.programId;
    select.replaceChildren(new Option("Select a program", ""));
    form.elements.assistanceType.value = "";
    select.disabled = true;
    save.disabled = true;
    show(programs, "Loading programs…");
    try {
        const data = await api("/api/staff/programs?" + new URLSearchParams({ query }));
        if (version !== programVersion) return;
        for (const program of data.items) {
            const option = new Option(program.programCode + " · " + program.programName, program.id);
            option.dataset.assistanceType = program.assistanceType;
            select.append(option);
        }
        const listProgram = listForm.elements.programId;
        const selected = listProgram.value;
        listProgram.replaceChildren(...Array.from(select.options, option => option.cloneNode(true)));
        if (Array.from(listProgram.options).some(option => option.value === selected)) listProgram.value = selected;
        listSave.disabled = !data.items.length;
        const note = data.totalElements > data.items.length ? " Refine the search to find other programs." : "";
        show(programs, data.items.length ? data.items.length + " program(s) available." + note
            : "No matching programs.");
        save.disabled = !csrf || !data.items.length;
    } catch (error) {
        if (version === programVersion) show(programs, error.message, "error");
    } finally {
        if (version === programVersion) select.disabled = false;
    }
}

function historyRow(item) {
    const row = document.createElement("tr");
    for (const value of [item.distributionCode, item.programId, item.distributionDate, item.quantity, item.status]) {
        row.insertCell().textContent = value;
    }
    const edit = document.createElement("button");
    edit.type = "button";
    edit.className = "icon-button";
    edit.textContent = "✎";
    edit.setAttribute("aria-label", "Edit status for " + item.distributionCode);
    edit.title = edit.getAttribute("aria-label");
    edit.addEventListener("click", () => {
        statusForm.dataset.id = item.id;
        statusForm.elements.status.value = item.status;
        show(statusMessage, "");
        statusDialog.showModal();
    });
    row.insertCell().append(edit);
    return row;
}

statusCancel.addEventListener("click", () => statusDialog.close());
statusDialog.addEventListener("cancel", event => {
    if (statusSave.disabled) event.preventDefault();
});
statusForm.addEventListener("submit", async event => {
    event.preventDefault();
    if (!csrf) return;
    statusCancel.disabled = statusSave.disabled = true;
    show(statusMessage, "Saving status…");
    try {
        await api(base + "/" + statusForm.dataset.id + "/status", {
            method: "PUT",
            headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
            body: JSON.stringify({ status: statusForm.elements.status.value })
        });
        statusDialog.close();
        await loadHistory(historyPage);
    } catch (error) {
        show(statusMessage, error.message, "error");
    } finally {
        statusCancel.disabled = statusSave.disabled = false;
    }
});

async function loadHistory(requestedPage = 0) {
    const version = ++historyVersion;
    previous.disabled = next.disabled = true;
    show(historyMessage, "Loading distribution history…");
    try {
        const data = await api(base + "?" + new URLSearchParams({ beneficiaryId: historyId, page: requestedPage }));
        if (version !== historyVersion) return;
        historyPage = data.page;
        document.querySelector("#distribution-history-results").replaceChildren(...data.items.map(historyRow));
        show(historyMessage, data.totalElements + " distribution(s) for beneficiary " + historyId + ".");
        previous.disabled = historyPage === 0;
        next.disabled = historyPage + 1 >= data.totalPages;
    } catch (error) {
        if (version === historyVersion) {
            document.querySelector("#distribution-history-results").replaceChildren();
            show(historyMessage, error.message, "error");
        }
    }
}

programSearch.addEventListener("submit", event => {
    event.preventDefault();
    loadPrograms(programSearch.elements.query.value.trim());
});
form.elements.programId.addEventListener("change", () => {
    form.elements.assistanceType.value = form.elements.programId.selectedOptions[0]?.dataset.assistanceType ?? "";
});
history.addEventListener("submit", event => {
    event.preventDefault();
    historyId = history.elements.beneficiaryId.value;
    loadHistory();
});
previous.addEventListener("click", () => loadHistory(historyPage - 1));
next.addEventListener("click", () => loadHistory(historyPage + 1));

form.addEventListener("submit", async event => {
    event.preventDefault();
    if (!csrf || !form.elements.programId.value) return;
    const values = new FormData(form);
    const payload = {
        programId: Number(values.get("programId")),
        beneficiaryId: Number(values.get("beneficiaryId")),
        distributionCode: values.get("distributionCode").trim(),
        assistanceType: values.get("assistanceType"),
        quantity: Number(values.get("quantity")),
        unit: values.get("unit").trim() || null,
        distributionDate: values.get("distributionDate")
    };
    save.disabled = true;
    show(formMessage, "Saving distribution…");
    try {
        const saved = await api(base, {
            method: "POST",
            headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
            body: JSON.stringify(payload)
        });
        show(formMessage, "Saved " + saved.distributionCode + " (ID " + saved.id + ").", "success");
        form.elements.distributionCode.value = "";
        historyId = history.elements.beneficiaryId.value = saved.beneficiaryId;
        await loadHistory();
    } catch (error) {
        show(formMessage, error.message, "error");
    } finally {
        save.disabled = form.elements.programId.disabled || form.elements.programId.options.length < 2;
    }
});

const now = new Date();
form.elements.distributionDate.value = [
    now.getFullYear(), String(now.getMonth() + 1).padStart(2, "0"), String(now.getDate()).padStart(2, "0")
].join("-");
listForm.elements.plannedDate.value = form.elements.distributionDate.value;

function renderMembers() {
    const rows = Array.from(memberIds, id => {
        const row = document.createElement("li");
        const remove = document.createElement("button");
        remove.type = "button";
        remove.className = "icon-button";
        remove.textContent = "×";
        remove.setAttribute("aria-label", "Remove beneficiary " + id);
        remove.addEventListener("click", () => {
            memberIds.delete(id);
            renderMembers();
            listForm.elements.memberId.focus();
        });
        row.append("Beneficiary " + id + " ", remove);
        return row;
    });
    document.querySelector("#distribution-list-members").replaceChildren(...rows);
}

document.querySelector("#add-distribution-list-member").addEventListener("click", () => {
    const input = listForm.elements.memberId;
    const id = input.valueAsNumber;
    if (!Number.isSafeInteger(id) || id < 1) {
        show(listMessage, "Enter a valid beneficiary ID.", "error");
        return;
    }
    if (memberIds.has(id) || memberIds.size === 50) {
        show(listMessage, memberIds.has(id) ? "This beneficiary is already in the list." :
            "A list can include up to 50 beneficiaries.", "error");
        return;
    }
    memberIds.add(id);
    input.value = "";
    input.focus();
    renderMembers();
    show(listMessage, "");
});

function displayList(data) {
    displayedList = data;
    const { list, members } = data;
    const reviewable = ["DRAFT", "UNDER_REVIEW"].includes(list.status);
    const ready = members.length > 0 && members.every(member => member.eligibilityStatus !== "PENDING");
    approveList.hidden = !reviewable;
    approveList.disabled = !ready;
    show(listDetails, list.listName + " · Program " + list.programId + " · " + list.plannedDate
        + (list.location ? " · " + list.location : "") + " · " + list.status);
    savedMembers.replaceChildren(...members.map(member => {
        const row = document.createElement("li");
        row.textContent = "Beneficiary " + member.beneficiaryId + " · " + member.eligibilityStatus;
        if (reviewable) {
            const review = document.createElement("form");
            const select = document.createElement("select");
            select.setAttribute("aria-label", "Eligibility for beneficiary " + member.beneficiaryId);
            select.append(new Option("Select eligibility", ""), new Option("Eligible", "ELIGIBLE"),
                new Option("Ineligible", "INELIGIBLE"));
            select.required = true;
            select.value = member.eligibilityStatus === "PENDING" ? "" : member.eligibilityStatus;
            const notes = document.createElement("input");
            notes.setAttribute("aria-label", "Review notes for beneficiary " + member.beneficiaryId);
            notes.placeholder = "Review notes (optional)";
            notes.maxLength = 500;
            notes.value = member.reviewNotes ?? "";
            const save = document.createElement("button");
            save.type = "submit";
            save.textContent = "Save review";
            review.append(select, notes, save);
            review.addEventListener("submit", event => {
                event.preventDefault();
                updateListReview(list.id, "/eligibility/" + member.beneficiaryId, "PUT",
                    "Eligibility saved for beneficiary " + member.beneficiaryId + ".",
                    { status: select.value, notes: notes.value.trim() || null });
            });
            row.append(review);
        } else if (member.reviewNotes) {
            const note = document.createElement("p");
            note.textContent = member.reviewNotes;
            row.append(note);
        }
        if (member.deliveryStatus) {
            const result = document.createElement("p");
            result.textContent = "Delivery " + member.deliveryCode + " · " + member.deliveryStatus;
            row.append(result);
        }
        if (list.status === "APPROVED" && member.eligibilityStatus === "ELIGIBLE"
                && (!member.deliveryStatus || member.deliveryStatus === "PENDING")) {
            const deliver = document.createElement("button");
            deliver.type = "button";
            deliver.textContent = "Record delivery";
            deliver.setAttribute("aria-label", "Record delivery for beneficiary " + member.beneficiaryId);
            deliver.addEventListener("click", () => {
                deliveryForm.reset();
                deliveryForm.dataset.listId = list.id;
                deliveryForm.dataset.beneficiaryId = member.beneficiaryId;
                deliveryForm.elements.date.value = [now.getFullYear(),
                    String(now.getMonth() + 1).padStart(2, "0"), String(now.getDate()).padStart(2, "0")].join("-");
                document.querySelector("#list-delivery-beneficiary").textContent =
                    "Beneficiary " + member.beneficiaryId + " · " + list.listCode;
                show(deliveryError, "");
                deliveryDialog.showModal();
            });
            row.append(deliver);
        }
        return row;
    }));
    show(eligibilityMessage, reviewable && !ready ? "Review every beneficiary before approval." : "");
}

async function updateListReview(id, suffix, method, success, payload, errorMessage = eligibilityMessage) {
    if (!csrf || reviewBusy) return;
    reviewBusy = true;
    const controls = [recentLists, listSave, approveList, ...savedMembers.querySelectorAll("button, input, select")];
    const disabled = controls.map(control => control.disabled);
    controls.forEach(control => { control.disabled = true; });
    show(eligibilityMessage, "Saving…");
    try {
        const headers = { [csrf.headerName]: csrf.token };
        if (payload) headers["Content-Type"] = "application/json";
        const data = await api(listPath + "/" + id + suffix, { method, headers, body: JSON.stringify(payload) });
        displayList(data);
        show(eligibilityMessage, success, "success");
        return true;
    } catch (error) {
        show(errorMessage, error.message, "error");
        if (errorMessage !== eligibilityMessage) show(eligibilityMessage, "");
        approveList.disabled = disabled[2];
    } finally {
        reviewBusy = false;
        controls.forEach((control, index) => {
            if (control !== approveList) control.disabled = disabled[index];
        });
    }
}

approveList.addEventListener("click", () => {
    updateListReview(displayedList.list.id, "/approve", "POST", "Distribution list approved.");
});

deliveryCancel.addEventListener("click", () => deliveryDialog.close());
deliveryDialog.addEventListener("cancel", event => {
    if (deliverySave.disabled) event.preventDefault();
});
deliveryForm.addEventListener("submit", async event => {
    event.preventDefault();
    if (deliverySave.disabled) return;
    const values = new FormData(deliveryForm);
    deliverySave.disabled = deliveryCancel.disabled = true;
    show(deliveryError, "");
    try {
        const saved = await updateListReview(deliveryForm.dataset.listId,
            "/deliveries/" + deliveryForm.dataset.beneficiaryId, "POST", "Delivery saved.", {
                quantity: Number(values.get("quantity")),
                unit: values.get("unit").trim() || null,
                date: values.get("date")
            }, deliveryError);
        if (saved) {
            deliveryDialog.close();
            historyId = history.elements.beneficiaryId.value = deliveryForm.dataset.beneficiaryId;
            await loadHistory();
            recentLists.focus();
        }
    } finally {
        deliverySave.disabled = deliveryCancel.disabled = false;
    }
});

async function loadRecentLists(id) {
    const lists = await api(listPath);
    recentLists.replaceChildren(new Option("Select a saved list", ""), ...lists.map(list =>
        new Option(list.listCode + " · " + list.listName + " · " + list.plannedDate, list.id)));
    if (id) recentLists.value = id;
}

recentLists.addEventListener("change", async () => {
    const version = ++detailVersion;
    const id = recentLists.value;
    savedMembers.replaceChildren();
    approveList.hidden = true;
    show(eligibilityMessage, "");
    show(listDetails, id ? "Loading list…" : "");
    if (!id) return;
    try {
        const data = await api(listPath + "/" + encodeURIComponent(id));
        if (version === detailVersion) displayList(data);
    } catch (error) {
        if (version === detailVersion) show(listDetails, error.message, "error");
    }
});

listForm.addEventListener("submit", async event => {
    event.preventDefault();
    if (listSave.disabled || !csrf || reviewBusy) return;
    if (!memberIds.size || listForm.elements.memberId.value) {
        show(listMessage, "Use Add beneficiary to include each beneficiary before saving.", "error");
        return;
    }
    const values = new FormData(listForm);
    const payload = {
        listCode: values.get("listCode").trim(),
        listName: values.get("listName").trim(),
        programId: Number(values.get("programId")),
        plannedDate: values.get("plannedDate"),
        location: values.get("location").trim() || null,
        beneficiaryIds: [...memberIds]
    };
    listSave.disabled = true;
    show(listMessage, "Saving list…");
    try {
        const data = await api(listPath, {
            method: "POST",
            headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
            body: JSON.stringify(payload)
        });
        ++detailVersion;
        displayList(data);
        show(listMessage, "Saved " + data.list.listCode + ".", "success");
        listForm.elements.listCode.value = "";
        memberIds.clear();
        renderMembers();
        await loadRecentLists(data.list.id).catch(() =>
            show(listMessage, "List saved. Refresh the page to reload recent lists.", "success"));
    } catch (error) {
        show(listMessage, error.message, "error");
    } finally {
        listSave.disabled = listForm.elements.programId.options.length < 2;
    }
});

loadRecentLists().catch(error => show(listDetails, error.message, "error"));

api("/api/auth/csrf").then(token => {
    csrf = token;
    return loadPrograms();
}).catch(error => show(formMessage, error.message, "error"));
