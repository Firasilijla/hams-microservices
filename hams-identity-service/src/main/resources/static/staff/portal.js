"use strict";

const labels = {
    ADMIN: "Administrator",
    REGISTRATION_OFFICER: "Registration officer",
    DISTRIBUTION_OFFICER: "Distribution officer",
    MONITORING_OFFICER: "Monitoring officer"
};

function status(element, text, tone = "") {
    element.textContent = text;
    element.className = tone;
}

async function getCsrfToken() {
    const response = await fetch("/api/auth/csrf", { cache: "no-store" });
    if (!response.ok) {
        throw new Error("The security token is unavailable. Reload this page.");
    }
    return response.json();
}

function activateSecureForm(form, csrf) {
    const input = document.createElement("input");
    input.type = "hidden";
    input.name = csrf.parameterName;
    input.value = csrf.token;
    form.append(input);
    form.querySelector("button").disabled = false;
}

async function prepareLogin(form) {
    const message = document.querySelector("#login-message");
    if (new URLSearchParams(location.search).has("error")) {
        status(message, "The username or password was not accepted.", "error");
    }
    try {
        activateSecureForm(form, await getCsrfToken());
    } catch (error) {
        status(message, error.message, "error");
    }
}

async function requestJson(path, options = {}) {
    const response = await fetch(path, { cache: "no-store", ...options });
    if (response.status === 401) {
        location.assign("/staff/login.html");
        throw new Error("Please sign in again.");
    }
    if (response.status === 409) throw new Error(options.method === "POST"
        ? "That username is already in use." : "That change conflicts with the current account.");
    if (response.status === 400) throw new Error("Check the account details and password length.");
    if (response.status === 403) throw new Error("This action is restricted to administrators.");
    if (!response.ok) throw new Error("The service is unavailable. Try again.");
    return response.status === 204 ? null : response.json();
}

function staffWriteOptions(csrf, method, data) {
    return {
        method,
        headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify(data)
    };
}

function iconButton(icon, label) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "icon-button";
    button.title = label;
    button.setAttribute("aria-label", label);
    button.textContent = icon;
    return button;
}

async function refreshDirectory(csrf, username) {
    const table = document.querySelector("#staff-list");
    const message = document.querySelector("#directory-message");
    try {
        const accounts = await requestJson("/api/admin/staff");
        const rows = accounts.map(account => {
            const row = document.createElement("tr");
            const values = [account.fullName, account.username, labels[account.role],
                account.enabled ? "Active" : "Disabled"];
            for (const value of values) {
                const cell = document.createElement("td");
                cell.textContent = value;
                row.append(cell);
            }
            const actions = document.createElement("td");
            actions.className = "staff-actions";
            const edit = iconButton("✎", "Edit");
            edit.addEventListener("click", () => openStaffEditor(account, username));
            actions.append(edit);
            if (account.username !== username) {
                const toggle = iconButton(account.enabled ? "⏻" : "↻", account.enabled ? "Deactivate" : "Reactivate");
                toggle.addEventListener("click", async () => {
                    if (account.enabled && !confirm("Deactivate " + account.username + "?")) return;
                    toggle.disabled = true;
                    try {
                        await requestJson("/api/admin/staff/" + account.id + "/status",
                            staffWriteOptions(csrf, "PUT", { enabled: !account.enabled }));
                        await refreshDirectory(csrf, username);
                        status(document.querySelector("#staff-message"),
                            account.username + (account.enabled ? " deactivated." : " reactivated."), "success");
                    } catch (error) {
                        status(message, error.message, "error");
                        toggle.disabled = false;
                    }
                });
                actions.append(toggle);
                const remove = iconButton("🗑︎", "Delete account");
                remove.classList.add("danger");
                remove.addEventListener("click", async () => {
                    if (!confirm("Permanently delete the account " + account.username + "?")) return;
                    remove.disabled = true;
                    try {
                        await requestJson("/api/admin/staff/" + account.id, {
                            method: "DELETE", headers: { [csrf.headerName]: csrf.token }
                        });
                        await refreshDirectory(csrf, username);
                        status(document.querySelector("#staff-message"), "Deleted " + account.username + ".", "success");
                    } catch (error) {
                        status(message, error.message, "error");
                        remove.disabled = false;
                    }
                });
                actions.append(remove);
            }
            row.append(actions);
            return row;
        });
        table.replaceChildren(...rows);
        status(message, rows.length ? "" : "No staff accounts yet.");
    } catch (error) {
        status(message, error.message, "error");
    }
}

function openStaffEditor(account, username) {
    const dialog = document.querySelector("#edit-staff-dialog");
    const form = document.querySelector("#edit-staff-form");
    form.dataset.accountId = account.id;
    form.elements.fullName.value = account.fullName;
    form.elements.role.value = account.role;
    form.elements.role.disabled = account.username === username;
    status(document.querySelector("#edit-staff-message"), "");
    dialog.showModal();
}

function prepareStaffForm(csrf, username) {
    const form = document.querySelector("#staff-form");
    const message = document.querySelector("#staff-message");
    const dialog = document.querySelector("#edit-staff-dialog");
    const editor = document.querySelector("#edit-staff-form");
    document.querySelector("#cancel-staff-edit").addEventListener("click", () => dialog.close());
    editor.addEventListener("submit", async event => {
        event.preventDefault();
        const button = editor.querySelector('button[type="submit"]');
        button.disabled = true;
        try {
            const account = await requestJson("/api/admin/staff/" + editor.dataset.accountId,
                staffWriteOptions(csrf, "PUT", {
                    fullName: editor.elements.fullName.value,
                    role: editor.elements.role.value
                }));
            dialog.close();
            await refreshDirectory(csrf, username);
            status(message, "Updated " + account.username + ".", "success");
        } catch (error) {
            status(document.querySelector("#edit-staff-message"), error.message, "error");
        } finally {
            button.disabled = false;
        }
    });
    form.addEventListener("submit", async event => {
        event.preventDefault();
        const button = form.querySelector("button");
        button.disabled = true;
        status(message, "Creating account…");
        try {
            const account = await requestJson("/api/admin/staff",
                staffWriteOptions(csrf, "POST", Object.fromEntries(new FormData(form))));
            form.reset();
            status(message, "Created account for " + account.fullName + ".", "success");
            await refreshDirectory(csrf, username);
        } catch (error) {
            status(message, error.message, "error");
        } finally {
            button.disabled = false;
        }
    });
}

async function prepareDashboard() {
    const summary = document.querySelector("#session-summary");
    try {
        const account = await requestJson("/api/auth/me");
        const csrf = await getCsrfToken();
        status(summary, "Signed in as " + account.username + ". " +
            account.roles.map(role => labels[role] ?? role).join(", ") + ".");
        activateSecureForm(document.querySelector("#sign-out-form"), csrf);
        document.querySelector("#beneficiary-workspace").hidden =
            !account.roles.some(role => role === "ADMIN" || role === "REGISTRATION_OFFICER");
        document.querySelector("#program-workspace").hidden =
            !account.roles.some(role => role === "ADMIN" || role === "DISTRIBUTION_OFFICER");
        document.querySelector("#distribution-workspace").hidden =
            document.querySelector("#program-workspace").hidden;
        document.querySelector("#reporting-workspace").hidden =
            !account.roles.some(role => ["ADMIN", "MONITORING_OFFICER"].includes(role));
        if (account.roles.includes("ADMIN")) {
            document.querySelector("#staff-management").hidden = false;
            prepareStaffForm(csrf, account.username);
            await refreshDirectory(csrf, account.username);
        }
    } catch (error) {
        status(summary, error.message, "error");
    }
}

const login = document.querySelector("#sign-in-form");
if (login) prepareLogin(login);
if (document.querySelector("#staff-dashboard")) prepareDashboard();
