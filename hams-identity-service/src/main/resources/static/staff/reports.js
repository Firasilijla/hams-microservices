"use strict";

const form = document.querySelector("#report-filters");
const lookup = document.querySelector("#program-lookup");
const select = form.elements.programId;
const programMessage = document.querySelector("#report-program-message");
const previous = document.querySelector("#previous-report-programs");
const next = document.querySelector("#next-report-programs");
const reportMessage = document.querySelector("#report-message");
const results = document.querySelector("#report-results");
const run = form.querySelector("button");
const download = document.querySelector("#download-report-csv");
const formatter = new Intl.NumberFormat("en");
let programPage = 0;
let programQuery = "";
let lookupVersion = 0;
let currentReport;

function updateDownload() {
    const matches = currentReport && currentReport.report.from === form.elements.from.value
        && currentReport.report.to === form.elements.to.value
        && String(currentReport.report.programId ?? "") === select.value;
    download.disabled = !matches;
    download.title = matches ? "" : "Run the report again after changing filters.";
}

form.addEventListener("input", updateDownload);

async function getReportData(path, params, options = {}) {
    const response = await fetch("/api/staff/reports/" + path + "?" + new URLSearchParams(params),
        { cache: "no-store", ...options });
    if (response.status === 401) location.assign("/staff/login.html");
    if (!response.ok) {
        const problem = await response.json().catch(() => null);
        const fallback = response.status === 403 ? "You do not have access to reports."
            : response.status === 400 ? "Check the filters." : "The requested service is unavailable.";
        throw new Error(problem?.detail || fallback);
    }
    return response.status === 204 ? null : response.json();
}

async function loadPrograms(query, page) {
    const version = ++lookupVersion;
    previous.disabled = next.disabled = true;
    programMessage.textContent = "Loading programs…";
    try {
        const data = await getReportData("programs", { query, page });
        if (version !== lookupVersion) return;
        const selected = select.selectedOptions[0];
        const options = data.items.map(program => new Option(program.programCode + " · " + program.programName, program.id));
        if (selected.value && !options.some(option => option.value === selected.value)) options.unshift(selected);
        select.replaceChildren(new Option("All programs", ""), ...options);
        select.value = selected.value;
        updateDownload();
        programPage = page;
        programQuery = query;
        programMessage.textContent = data.totalElements ? data.totalElements + " matching program(s)." : "No matching programs.";
        previous.disabled = page === 0;
        next.disabled = page + 1 >= data.totalPages;
    } catch (error) {
        if (version === lookupVersion) programMessage.textContent = error.message;
    }
}

lookup.addEventListener("submit", event => {
    event.preventDefault();
    loadPrograms(lookup.elements.query.value.trim(), 0);
});
previous.addEventListener("click", () => loadPrograms(programQuery, programPage - 1));
next.addEventListener("click", () => loadPrograms(programQuery, programPage + 1));

form.addEventListener("submit", async event => {
    event.preventDefault();
    const filters = new FormData(form);
    if (!filters.get("programId")) filters.delete("programId");
    const programLabel = select.selectedOptions[0].textContent;
    results.hidden = true;
    currentReport = undefined;
    updateDownload();
    if (filters.get("from") > filters.get("to")) {
        reportMessage.textContent = "The start date must be on or before the end date.";
        return;
    }
    run.disabled = true;
    reportMessage.textContent = "Loading report…";
    try {
        const report = await getReportData("summary", filters);
        document.querySelector("#report-period").textContent = report.from + " to " + report.to + " · " + programLabel;
        for (const metric of ["beneficiaries", "beneficiariesServed", "distributions", "completed", "pending", "unsuccessful"]) {
            document.querySelector("#metric-" + metric).textContent = formatter.format(report.counts[metric]);
        }
        reportMessage.textContent = report.counts.distributions === 0 ? "No distributions match these filters." : "";
        currentReport = { report, programLabel };
        updateDownload();
        results.hidden = false;
    } catch (error) {
        reportMessage.textContent = error.message;
    } finally {
        run.disabled = false;
    }
});

function csvText(value) {
    const safe = /^[\s\u0000-\u001f]*[=+@-]|^[\t\r\n]/.test(value) ? "'" + value : value;
    return '"' + safe.replaceAll('"', '""') + '"';
}

download.addEventListener("click", () => {
    if (download.disabled || !currentReport) return;
    const { report, programLabel } = currentReport;
    const { from, to, programId, counts } = report;
    const header = ["From", "To", "Program ID", "Program", "Unique beneficiaries",
        "Unique beneficiaries served", "Total distributions", "Completed", "Pending", "Unsuccessful"];
    const row = [csvText(from), csvText(to), programId ?? "", csvText(programLabel),
        counts.beneficiaries, counts.beneficiariesServed, counts.distributions,
        counts.completed, counts.pending, counts.unsuccessful];
    const file = new Blob(["\uFEFF", header.join(","), "\r\n", row.join(","), "\r\n"],
        { type: "text/csv;charset=utf-8" });
    const url = URL.createObjectURL(file);
    const link = document.createElement("a");
    const program = programId == null ? "all-programs" : "program-" + programId;
    link.href = url;
    link.download = "hams-distributions-" + from + "-to-" + to + "-" + program + ".csv";
    document.body.append(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
});

function dateValue(date) {
    return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, "0"),
        String(date.getDate()).padStart(2, "0")].join("-");
}

const today = new Date();
form.elements.from.value = dateValue(new Date(today.getFullYear(), today.getMonth(), 1));
form.elements.to.value = dateValue(today);
loadPrograms("", 0);
form.requestSubmit();

const qualityStatus = document.querySelector("#quality-status");
const issueRows = document.querySelector("#quality-issues");
const qualityMessage = document.querySelector("#quality-message");
const scan = document.querySelector("#scan-quality");
const previousIssues = document.querySelector("#previous-quality");
const nextIssues = document.querySelector("#next-quality");
const reviewDialog = document.querySelector("#quality-dialog");
const reviewForm = document.querySelector("#quality-review");
const reviewError = document.querySelector("#quality-review-error");
const reviewSave = reviewForm.querySelector('[type="submit"]');
const reviewCancel = document.querySelector("#cancel-quality-review");
let issuePage = 0;
let issuesVersion = 0;

async function csrfHeaders() {
    const response = await fetch("/api/auth/csrf", { cache: "no-store" });
    if (!response.ok) throw new Error("Could not verify your session. Reload the page and try again.");
    const csrf = await response.json();
    return { [csrf.headerName]: csrf.token, "Content-Type": "application/json" };
}

function issueRow(issue) {
    const row = document.createElement("tr");
    for (const text of [issue.sourceRecordId, issue.description, issue.severity, issue.status]) {
        row.insertCell().textContent = text;
    }
    const edit = document.createElement("button");
    edit.type = "button";
    edit.textContent = "Review";
    edit.setAttribute("aria-label", "Review issue " + issue.id);
    edit.addEventListener("click", () => {
        reviewForm.dataset.issueId = issue.id;
        reviewForm.elements.status.value = issue.status;
        reviewForm.elements.notes.value = issue.resolutionNotes ?? "";
        document.querySelector("#quality-review-context").textContent =
            "Distribution " + issue.sourceRecordId + " · " + issue.description;
        document.querySelector("#quality-reviewer").textContent = issue.reviewedBy
            ? "Last reviewed by " + issue.reviewedBy : "";
        reviewError.textContent = "";
        reviewDialog.showModal();
    });
    row.insertCell().append(edit);
    return row;
}

async function loadIssues(page = 0, notice = "") {
    const version = ++issuesVersion;
    previousIssues.disabled = nextIssues.disabled = true;
    const filters = { page };
    if (qualityStatus.value) filters.status = qualityStatus.value;
    qualityMessage.textContent = "Loading issues…";
    try {
        const result = await getReportData("quality", filters);
        if (version !== issuesVersion) return;
        if (page > 0 && result.items.length === 0) return loadIssues(page - 1, notice);
        issuePage = result.page;
        issueRows.replaceChildren(...result.items.map(issueRow));
        previousIssues.disabled = issuePage === 0;
        nextIssues.disabled = !result.hasNext;
        qualityMessage.textContent = [notice, result.items.length ? "" : "No issues match this status."]
            .filter(Boolean).join(" ");
    } catch (error) {
        if (version !== issuesVersion) return;
        issueRows.replaceChildren();
        qualityMessage.textContent = error.message;
    }
}

qualityStatus.addEventListener("change", () => loadIssues());
previousIssues.addEventListener("click", () => loadIssues(issuePage - 1));
nextIssues.addEventListener("click", () => loadIssues(issuePage + 1));

scan.addEventListener("click", async () => {
    if (!form.reportValidity()) return;
    const filters = new FormData(form);
    if (!filters.get("programId")) filters.delete("programId");
    if (filters.get("from") > filters.get("to")) {
        qualityMessage.textContent = "The start date must be on or before the end date.";
        return;
    }
    scan.disabled = true;
    qualityMessage.textContent = "Scanning distributions…";
    try {
        const result = await getReportData("quality/scan", filters, { method: "POST", headers: await csrfHeaders() });
        qualityStatus.value = "";
        await loadIssues(0, "Scan finished. Matching issues: " + result.matches + ".");
    } catch (error) {
        qualityMessage.textContent = error.message;
    } finally {
        scan.disabled = false;
    }
});

reviewCancel.addEventListener("click", () => reviewDialog.close());
reviewDialog.addEventListener("cancel", event => {
    if (reviewSave.disabled) event.preventDefault();
});
reviewForm.addEventListener("submit", async event => {
    event.preventDefault();
    const status = reviewForm.elements.status.value;
    const notes = reviewForm.elements.notes.value.trim();
    if (status === "RESOLVED" && !notes) {
        reviewError.textContent = "Add a resolution note before saving.";
        return;
    }
    reviewSave.disabled = reviewCancel.disabled = true;
    reviewError.textContent = "";
    try {
        await getReportData("quality/" + reviewForm.dataset.issueId, {}, {
            method: "PUT", headers: await csrfHeaders(), body: JSON.stringify({ status, notes })
        });
        reviewDialog.close();
        await loadIssues(issuePage, "Review saved.");
        qualityStatus.focus();
    } catch (error) {
        reviewError.textContent = error.message;
    } finally {
        reviewSave.disabled = reviewCancel.disabled = false;
    }
});

loadIssues();
