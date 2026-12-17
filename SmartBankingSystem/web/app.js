const state = {
    accounts: [],
    filter: ""
};

const fmtCurrency = (num) => {
    const val = Number(num || 0);
    return val.toLocaleString("en-US", {
        style: "currency",
        currency: "USD",
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
};

function escapeHtml(str) {
    return String(str ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function showToast(type, title, message) {
    const container = document.getElementById("toast-container");
    const toast = document.createElement("div");
    toast.className = `toast ${type}`;
    toast.innerHTML = `<span class="toast-title">${escapeHtml(title)}</span><span>${escapeHtml(message)}</span>`;
    container.appendChild(toast);
    setTimeout(() => {
        toast.remove();
    }, 5500);
}

async function apiRequest(url, options = {}) {
    const res = await fetch(url, {
        headers: { "Content-Type": "application/json" },
        ...options
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
        const err = new Error(data.message || data.error || `HTTP ${res.status}`);
        err.exceptionName = data.exception || "BankingError";
        throw err;
    }
    return data;
}

async function loadAccounts() {
    try {
        const data = await apiRequest("/api/accounts");
        state.accounts = data.accounts || [];
        renderDashboard(data);
    } catch (err) {
        showToast("error", err.exceptionName || "Load Error", err.message);
    }
}

function renderDashboard(data) {
    const accounts = state.accounts;
    const summary = data?.summary || {};
    const loanEligibleAccounts = accounts.filter((a) => a.loanEligible);
    const totalMaxLoan = loanEligibleAccounts.reduce((acc, a) => acc + Number(a.maxLoanAmount || 0), 0);
    const totalTxns = accounts.reduce((acc, a) => acc + Number(a.transactionCount || 0), 0);

    document.getElementById("kpi-total-accounts").textContent = summary.totalAccounts ?? accounts.length;
    document.getElementById("kpi-account-split").textContent =
        `${summary.savingsCount ?? 0} Savings • ${summary.currentCount ?? 0} Current`;
    document.getElementById("kpi-total-balance").textContent = fmtCurrency(summary.totalBalance ?? 0);
    document.getElementById("kpi-loan-eligible").textContent = loanEligibleAccounts.length;
    document.getElementById("kpi-max-loan-total").textContent = `Max capacity: ${fmtCurrency(totalMaxLoan)}`;
    document.getElementById("kpi-total-txns").textContent = totalTxns;

    renderAccountsTable();
}

function renderAccountsTable() {
    const tbody = document.getElementById("accounts-tbody");
    const q = state.filter.trim().toLowerCase();
    const filtered = state.accounts.filter((a) =>
        !q ||
        a.accountNumber.toLowerCase().includes(q) ||
        a.holderName.toLowerCase().includes(q) ||
        a.accountType.toLowerCase().includes(q)
    );

    if (filtered.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="empty-cell">No matching accounts found.</td></tr>`;
        return;
    }

    tbody.innerHTML = filtered.map((acc) => {
        const isSavings = acc.accountType === "SavingsAccount";
        const typeBadge = isSavings
            ? `<span class="badge badge-savings">Savings</span>`
            : `<span class="badge badge-current">Current</span>`;
        const ruleText = isSavings
            ? `${Number(acc.interestRatePercent).toFixed(2)}% p.a. &bull; Min Bal ${fmtCurrency(acc.minimumBalance)}`
            : `0.00% &bull; Overdraft ${fmtCurrency(acc.overdraftLimit)}`;
        const loanBadge = acc.loanEligible
            ? `<span class="badge badge-loan-yes">YES</span><div class="acc-sub">Max: ${fmtCurrency(acc.maxLoanAmount)}</div>`
            : `<span class="badge badge-loan-no">NO</span><div class="acc-sub">Max: $0.00</div>`;
        const balClass = acc.balance < 0 ? "balance-negative" : "balance-positive";

        return `
            <tr>
                <td>
                    <div class="acc-primary">${escapeHtml(acc.accountNumber)}</div>
                    <div>${escapeHtml(acc.holderName)}</div>
                    <div class="acc-sub">${escapeHtml(acc.email)} &bull; ${escapeHtml(acc.phone)}</div>
                </td>
                <td>${typeBadge}</td>
                <td>
                    <div class="${balClass}">${fmtCurrency(acc.balance)}</div>
                    <div class="acc-sub">Avail: ${fmtCurrency(acc.availableFunds)}</div>
                </td>
                <td><span class="acc-sub">${ruleText}</span></td>
                <td>${loanBadge}</td>
                <td class="text-right">
                    <div class="row-actions">
                        <button class="btn btn-ghost btn-sm" data-action="statement" data-acc="${escapeHtml(acc.accountNumber)}">Statement (${acc.transactionCount})</button>
                        <button class="btn btn-ghost btn-sm" data-action="prefill-deposit" data-acc="${escapeHtml(acc.accountNumber)}">Deposit</button>
                        <button class="btn btn-ghost btn-sm" data-action="prefill-withdraw" data-acc="${escapeHtml(acc.accountNumber)}">Withdraw</button>
                        <button class="btn btn-ghost btn-sm" data-action="prefill-transfer" data-acc="${escapeHtml(acc.accountNumber)}">Transfer</button>
                    </div>
                </td>
            </tr>
        `;
    }).join("");
}

function switchTab(tabName) {
    document.querySelectorAll(".tab-btn").forEach((btn) => {
        btn.classList.toggle("active", btn.dataset.tab === tabName);
    });
    document.querySelectorAll(".tab-panel").forEach((panel) => {
        panel.classList.toggle("active", panel.dataset.panel === tabName);
    });
}

function openModal(id) {
    document.getElementById(id).classList.remove("hidden");
}

function closeModal(id) {
    document.getElementById(id).classList.add("hidden");
}

async function openStatement(accountNumber) {
    try {
        const data = await apiRequest(`/api/statement?accountNumber=${encodeURIComponent(accountNumber)}`);
        const acc = data.account;
        const txns = data.transactions || [];

        document.getElementById("stmt-title").textContent = `Mini Statement — ${acc.accountNumber}`;
        document.getElementById("stmt-subtitle").textContent = `${acc.holderName} (${acc.accountType})`;
        document.getElementById("stmt-account-meta").innerHTML = `
            <div><strong>Balance:</strong> ${fmtCurrency(acc.balance)}</div>
            <div><strong>Loan Eligible:</strong> ${acc.loanEligible ? `YES (${fmtCurrency(acc.maxLoanAmount)})` : "NO"}</div>
            <div><strong>Customer ID:</strong> ${escapeHtml(acc.customerId)}</div>
            <div><strong>Transactions:</strong> ${txns.length}</div>
        `;

        const list = document.getElementById("stmt-list");
        if (txns.length === 0) {
            list.innerHTML = `<div class="empty-cell">No transactions recorded yet for this account.</div>`;
        } else {
            list.innerHTML = [...txns].reverse().map((t) => `
                <div class="txn-item">
                    <div class="txn-top">
                        <span class="txn-type ${escapeHtml(t.type)}">${escapeHtml(t.type)}</span>
                        <span class="txn-amount">${fmtCurrency(t.amount)}</span>
                    </div>
                    <div>${escapeHtml(t.note)}</div>
                    <div class="txn-details">
                        <span>${escapeHtml(t.transactionId)} &bull; ${escapeHtml(t.timestamp)}</span>
                        <span>Bal after: <strong>${fmtCurrency(t.balanceAfter)}</strong></span>
                    </div>
                </div>
            `).join("");
        }
        openModal("statement-drawer");
    } catch (err) {
        showToast("error", err.exceptionName || "Statement Error", err.message);
    }
}

document.addEventListener("DOMContentLoaded", () => {
    loadAccounts();

    document.getElementById("btn-refresh").addEventListener("click", loadAccounts);
    document.getElementById("btn-open-create").addEventListener("click", () => openModal("create-modal"));

    document.getElementById("search-accounts").addEventListener("input", (e) => {
        state.filter = e.target.value;
        renderAccountsTable();
    });

    document.querySelectorAll(".tab-btn").forEach((btn) => {
        btn.addEventListener("click", () => switchTab(btn.dataset.tab));
    });

    document.querySelectorAll("[data-close]").forEach((btn) => {
        btn.addEventListener("click", () => closeModal(btn.dataset.close));
    });

    document.querySelectorAll(".modal-backdrop, .drawer-backdrop").forEach((backdrop) => {
        backdrop.addEventListener("click", (e) => {
            if (e.target === backdrop) {
                backdrop.classList.add("hidden");
            }
        });
    });

    document.getElementById("accounts-tbody").addEventListener("click", (e) => {
        const btn = e.target.closest("button[data-action]");
        if (!btn) return;
        const accNo = btn.dataset.acc;
        switch (btn.dataset.action) {
            case "statement":
                openStatement(accNo);
                break;
            case "prefill-deposit":
                switchTab("deposit");
                document.getElementById("dep-account").value = accNo;
                document.getElementById("dep-amount").focus();
                break;
            case "prefill-withdraw":
                switchTab("withdraw");
                document.getElementById("wd-account").value = accNo;
                document.getElementById("wd-amount").focus();
                break;
            case "prefill-transfer":
                switchTab("transfer");
                document.getElementById("tr-from").value = accNo;
                document.getElementById("tr-to").focus();
                break;
        }
    });

    // Create Account
    document.getElementById("form-create-account").addEventListener("submit", async (e) => {
        e.preventDefault();
        const form = e.target;
        const payload = Object.fromEntries(new FormData(form).entries());
        try {
            const res = await apiRequest("/api/accounts", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            showToast("success", "Account Created", res.message);
            form.reset();
            document.getElementById("ca-deposit").value = "0";
            closeModal("create-modal");
            await loadAccounts();
        } catch (err) {
            showToast("error", err.exceptionName || "Creation Failed", err.message);
        }
    });

    // Deposit
    document.getElementById("form-deposit").addEventListener("submit", async (e) => {
        e.preventDefault();
        const form = e.target;
        const payload = Object.fromEntries(new FormData(form).entries());
        try {
            const res = await apiRequest("/api/deposit", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            showToast("success", "Deposit Successful", `${res.message} New balance: ${fmtCurrency(res.newBalance)}`);
            form.reset();
            await loadAccounts();
        } catch (err) {
            showToast("error", err.exceptionName || "Deposit Failed", err.message);
        }
    });

    // Withdraw
    document.getElementById("form-withdraw").addEventListener("submit", async (e) => {
        e.preventDefault();
        const form = e.target;
        const payload = Object.fromEntries(new FormData(form).entries());
        try {
            const res = await apiRequest("/api/withdraw", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            showToast("success", "Withdrawal Successful", `${res.message} New balance: ${fmtCurrency(res.newBalance)}`);
            form.reset();
            await loadAccounts();
        } catch (err) {
            showToast("error", err.exceptionName || "Withdrawal Failed", err.message);
        }
    });

    // Transfer
    document.getElementById("form-transfer").addEventListener("submit", async (e) => {
        e.preventDefault();
        const form = e.target;
        const payload = Object.fromEntries(new FormData(form).entries());
        try {
            const res = await apiRequest("/api/transfer", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            showToast("success", "Transfer Successful", res.message);
            form.reset();
            await loadAccounts();
        } catch (err) {
            showToast("error", err.exceptionName || "Transfer Failed", err.message);
        }
    });

    // Apply Annual Interest (Polymorphism Demo)
    document.getElementById("btn-apply-interest").addEventListener("click", async () => {
        try {
            const res = await apiRequest("/api/interest", { method: "POST" });
            showToast("success", "Annual Interest Applied", res.message);
            const tbody = document.getElementById("interest-tbody");
            tbody.innerHTML = (res.results || []).map((r) => `
                <tr>
                    <td><strong>${escapeHtml(r.accountNumber)}</strong></td>
                    <td>${escapeHtml(r.holderName)}</td>
                    <td><code>${escapeHtml(r.accountType)}</code></td>
                    <td><strong>${fmtCurrency(r.interestCredited)}</strong></td>
                    <td>${fmtCurrency(r.newBalance)}</td>
                </tr>
            `).join("");
            openModal("interest-modal");
            await loadAccounts();
        } catch (err) {
            showToast("error", err.exceptionName || "Interest Error", err.message);
        }
    });
});
