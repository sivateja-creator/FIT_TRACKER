const user = renderAppLayout("payments.html", "Payments & Receipts", "Track full/partial payments, balances, receipts & refunds", ["ADMIN", "RECEPTIONIST"]);
const isAdmin = user && user.role === "ADMIN";
let allPayments = [];
let membershipsCache = [];

if (user) {
    loadPaymentsPage();
}

async function loadPaymentsPage() {
    try {
        const [payments, memberships] = await Promise.all([
            apiFetch("/payments"),
            apiFetch("/memberships")
        ]);
        allPayments = payments;
        membershipsCache = memberships;

        const totalCollected = payments
            .filter(p => p.paymentType === "PAYMENT" && p.paymentStatus !== "CANCELLED")
            .reduce((s, p) => s + Number(p.amount), 0);
        const totalRefunded = payments
            .filter(p => p.paymentType === "REFUND" && p.paymentStatus === "COMPLETED")
            .reduce((s, p) => s + Number(p.amount), 0);
        const pendingBalance = memberships
            .filter(m => m.status !== "CANCELLED")
            .reduce((s, m) => s + Number(m.balanceAmount || 0), 0);

        document.getElementById("pay-kpis").innerHTML = `
            <div class="kpi-card">
                <div><div class="kpi-label">Net Collected (All Time)</div><div class="kpi-value text-success">${formatINR(totalCollected - totalRefunded)}</div><div class="kpi-sub">Gross ${formatINR(totalCollected)}</div></div>
                <div class="kpi-icon kpi-green">₹</div>
            </div>
            <div class="kpi-card">
                <div><div class="kpi-label">Pending Balances</div><div class="kpi-value text-warning">${formatINR(pendingBalance)}</div><div class="kpi-sub">From partial/unpaid plans</div></div>
                <div class="kpi-icon kpi-amber">⧗</div>
            </div>
            <div class="kpi-card">
                <div><div class="kpi-label">Total Refunds</div><div class="kpi-value text-danger">${formatINR(totalRefunded)}</div><div class="kpi-sub">${payments.length} ledger entries</div></div>
                <div class="kpi-icon kpi-red">↩</div>
            </div>
        `;
        renderPayments();
    } catch (err) {
        showToast(err.message, "error");
    }
}

function renderPayments() {
    const q = document.getElementById("pay-search").value.trim().toLowerCase();
    const list = allPayments.filter(p =>
        !q ||
        p.memberName.toLowerCase().includes(q) ||
        p.receiptNumber.toLowerCase().includes(q) ||
        String(p.transactionReference || "").toLowerCase().includes(q)
    );
    const tbody = document.getElementById("pay-tbody");
    if (!list.length) {
        tbody.innerHTML = `<tr><td colspan="8" class="empty-state">No payment transactions match.</td></tr>`;
        return;
    }
    tbody.innerHTML = list.map(p => `
        <tr>
            <td><strong>${escapeHtml(p.receiptNumber)}</strong></td>
            <td><strong>${escapeHtml(p.memberName)}</strong><div class="text-muted" style="font-size:0.76rem">${escapeHtml(p.planName)} (#${p.membershipId})</div></td>
            <td>${formatDate(p.paymentDate)}</td>
            <td>${p.paymentMethod}<div class="text-muted" style="font-size:0.75rem">${escapeHtml(p.transactionReference || "—")}</div></td>
            <td>${statusBadge(p.paymentType)}</td>
            <td class="${p.paymentType === 'REFUND' ? 'text-danger' : 'text-success'} fw-bold">${p.paymentType === 'REFUND' ? '-' : ''}${formatINR(p.amount)}</td>
            <td>${statusBadge(p.paymentStatus)}</td>
            <td>
                <div class="action-group">
                    <button class="btn btn-soft-blue btn-sm" onclick="showReceipt(${p.id})">Receipt</button>
                    ${isAdmin && p.paymentType === "PAYMENT" && p.paymentStatus === "COMPLETED" ? `<button class="btn btn-soft-danger btn-sm" onclick="openRefund(${p.id})">Refund</button>` : ""}
                </div>
            </td>
        </tr>
    `).join("");
}

function openPaymentModal() {
    const unpaid = membershipsCache.filter(m => m.status !== "CANCELLED" && Number(m.balanceAmount) > 0);
    const sel = document.getElementById("pay-membership");
    if (!unpaid.length) {
        showToast("All memberships are currently fully paid!", "warning");
        return;
    }
    sel.innerHTML = unpaid.map(m =>
        `<option value="${m.id}" data-bal="${m.balanceAmount}" data-price="${m.planPrice}">#${m.id} ${escapeHtml(m.memberName)} — ${escapeHtml(m.planName)} (Balance: ${formatINR(m.balanceAmount)})</option>`
    ).join("");
    document.getElementById("pay-date").value = todayISO();
    document.getElementById("pay-ref").value = "";
    document.getElementById("pay-notes").value = "";
    fillBalanceHint();
    openModal("pay-modal");
}

function fillBalanceHint() {
    const sel = document.getElementById("pay-membership");
    const opt = sel.options[sel.selectedIndex];
    if (!opt) return;
    document.getElementById("bal-hint").textContent = `Plan Price: ${formatINR(opt.dataset.price)} · Remaining Balance: ${formatINR(opt.dataset.bal)}. You may enter a partial or full payment.`;
    document.getElementById("pay-amount").value = opt.dataset.bal;
    document.getElementById("pay-amount").max = opt.dataset.bal;
}

document.getElementById("pay-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        await apiFetch("/payments", {
            method: "POST",
            body: JSON.stringify({
                membershipId: Number(document.getElementById("pay-membership").value),
                amount: Number(document.getElementById("pay-amount").value),
                paymentDate: document.getElementById("pay-date").value || todayISO(),
                paymentMethod: document.getElementById("pay-method").value,
                transactionReference: document.getElementById("pay-ref").value.trim() || null,
                notes: document.getElementById("pay-notes").value.trim() || null
            })
        });
        showToast("Payment recorded and receipt generated!");
        closeModal("pay-modal");
        loadPaymentsPage();
    } catch (err) {
        showToast(err.message, "error");
    }
});

function openRefund(id) {
    const p = allPayments.find(x => x.id === id);
    if (!p) return;
    document.getElementById("rf-pay-id").value = p.id;
    document.getElementById("rf-info").textContent = `Refunding payment ${p.receiptNumber} (${formatINR(p.amount)}) for ${p.memberName}.`;
    document.getElementById("rf-amount").value = p.amount;
    document.getElementById("rf-amount").max = p.amount;
    document.getElementById("rf-method").value = p.paymentMethod;
    document.getElementById("rf-reason").value = "";
    openModal("refund-modal");
}

document.getElementById("refund-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = document.getElementById("rf-pay-id").value;
    try {
        await apiFetch(`/payments/${id}/refund`, {
            method: "POST",
            body: JSON.stringify({
                amount: Number(document.getElementById("rf-amount").value),
                paymentMethod: document.getElementById("rf-method").value,
                reason: document.getElementById("rf-reason").value.trim()
            })
        });
        showToast("Refund processed (ledger preserved)");
        closeModal("refund-modal");
        loadPaymentsPage();
    } catch (err) {
        showToast(err.message, "error");
    }
});

function showReceipt(id) {
    const p = allPayments.find(x => x.id === id);
    if (!p) return;
    document.getElementById("receipt-body").innerHTML = `
        <div class="receipt-box">
            <div class="receipt-header">
                <div>
                    <div style="font-weight:900;font-size:1.3rem;color:var(--secondary)">PowerFit Fitness Center</div>
                    <div class="text-muted" style="font-size:0.8rem">Powered by FitTrack Management System</div>
                </div>
                <div style="text-align:right">
                    <div style="font-weight:800;font-size:0.95rem">${escapeHtml(p.receiptNumber)}</div>
                    <div class="text-muted" style="font-size:0.8rem">${formatDate(p.paymentDate)}</div>
                </div>
            </div>
            <div class="receipt-row"><span>Member Name</span><strong>${escapeHtml(p.memberName)}</strong></div>
            <div class="receipt-row"><span>Email</span><span>${escapeHtml(p.memberEmail)}</span></div>
            <div class="receipt-row"><span>Plan / Subscription</span><strong>${escapeHtml(p.planName)} (#${p.membershipId})</strong></div>
            <div class="receipt-row"><span>Transaction Type</span><strong>${p.paymentType}</strong></div>
            <div class="receipt-row"><span>Payment Method</span><strong>${p.paymentMethod}</strong></div>
            <div class="receipt-row"><span>Reference</span><span>${escapeHtml(p.transactionReference || "N/A")}</span></div>
            <div class="receipt-row"><span>Status</span>${statusBadge(p.paymentStatus)}</div>
            <div class="receipt-row"><span>Membership Balance After</span><strong>${formatINR(p.membershipBalanceAfter)}</strong></div>
            ${p.notes ? `<div class="receipt-row"><span>Notes</span><span>${escapeHtml(p.notes)}</span></div>` : ""}
            <div class="receipt-total">
                <span>${p.paymentType === 'REFUND' ? 'Refund Amount' : 'Amount Paid'}</span>
                <span>${formatINR(p.amount)}</span>
            </div>
            <div class="text-muted mt-3" style="font-size:0.76rem;text-align:center">Recorded by ${escapeHtml(p.recordedBy || "system")} · Computer-generated receipt</div>
        </div>
    `;
    openModal("receipt-modal");
}
