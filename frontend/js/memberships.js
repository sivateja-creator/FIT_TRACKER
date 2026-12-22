const user = renderAppLayout("memberships.html", "Memberships & Plans", "Automated expiry dates, renewals & partial balance tracking", ["ADMIN", "RECEPTIONIST", "TRAINER"]);
const isAdmin = user && user.role === "ADMIN";
const canCreate = user && (user.role === "ADMIN" || user.role === "RECEPTIONIST");
let plansCache = [];
let membersCache = [];

if (user) {
    let acts = "";
    if (isAdmin) acts += `<button class="btn btn-outline btn-sm" onclick="openAddPlan()">+ New Plan</button>`;
    if (canCreate) acts += `<button class="btn btn-primary btn-sm" onclick="openCreateSub()">+ Assign Membership</button>`;
    document.getElementById("topbar-actions").innerHTML = acts;
    initMemberships();
}

function switchTab(tab) {
    document.getElementById("tab-subs").classList.toggle("active", tab === "subs");
    document.getElementById("tab-plans").classList.toggle("active", tab === "plans");
    document.getElementById("panel-subs").classList.toggle("hidden", tab !== "subs");
    document.getElementById("panel-plans").classList.toggle("hidden", tab !== "plans");
}

async function initMemberships() {
    await Promise.all([loadPlans(), loadMembers(), loadMemberships()]);
}

async function loadMembers() {
    membersCache = await apiFetch("/members");
}

async function loadPlans() {
    plansCache = await apiFetch("/membership-plans");
    const grid = document.getElementById("plans-cards");
    grid.innerHTML = plansCache.map(p => `
        <div class="plan-card ${p.active ? "" : "opacity-60"}">
            <div style="display:flex;justify-content:space-between;align-items:center">
                <span class="badge ${p.active ? "badge-success" : "badge-muted"}">${p.active ? "Active" : "Inactive"}</span>
                <span class="text-muted" style="font-size:0.78rem">#${p.id}</span>
            </div>
            <div style="font-size:1.2rem;font-weight:800;margin-top:10px">${escapeHtml(p.name)}</div>
            <div class="plan-price">${formatINR(p.price)}</div>
            <div class="plan-duration">${p.durationDays} Days</div>
            <div class="plan-desc">${escapeHtml(p.description || "")}</div>
            ${isAdmin ? `
                <div class="action-group">
                    <button class="btn btn-outline btn-sm" style="flex:1" onclick="openEditPlan(${p.id})">Edit</button>
                    ${p.active ? `<button class="btn btn-soft-danger btn-sm" onclick="deactivatePlan(${p.id})">Retire</button>` : ""}
                </div>` : ""}
        </div>
    `).join("");
}

async function loadMemberships() {
    const status = document.getElementById("sub-status-filter").value;
    const qs = status ? `?status=${status}` : "";
    try {
        const list = await apiFetch(`/memberships${qs}`);
        document.getElementById("sub-count").textContent = `${list.length} subscription(s)`;
        const tbody = document.getElementById("subs-tbody");
        if (!list.length) {
            tbody.innerHTML = `<tr><td colspan="8" class="empty-state">No memberships found.</td></tr>`;
            return;
        }
        tbody.innerHTML = list.map(m => `
            <tr>
                <td><strong>#${m.id}</strong></td>
                <td>
                    <strong>${escapeHtml(m.memberName)}</strong>
                    <div class="text-muted" style="font-size:0.76rem">${escapeHtml(m.memberEmail)}</div>
                </td>
                <td><strong>${escapeHtml(m.planName)}</strong><div class="text-muted" style="font-size:0.76rem">${m.durationDays} days</div></td>
                <td>${formatDate(m.startDate)} → <strong>${formatDate(m.endDate)}</strong></td>
                <td>${m.status === "ACTIVE" ? `<strong>${m.daysRemaining}d</strong>` : "—"}</td>
                <td>
                    <div>${formatINR(m.planPrice)} &nbsp;${statusBadge(m.paymentStatus)}</div>
                    <div class="text-muted" style="font-size:0.76rem">Paid: ${formatINR(m.paidAmount)} · Bal: <strong class="${Number(m.balanceAmount) > 0 ? "text-warning" : "text-success"}">${formatINR(m.balanceAmount)}</strong></div>
                </td>
                <td>${statusBadge(m.status)}</td>
                <td>
                    <div class="action-group">
                        ${canCreate ? `<button class="btn btn-soft-primary btn-sm" onclick="openRenewSub(${m.memberId}, '${escapeHtml(m.memberName)}')">Renew</button>` : ""}
                        ${isAdmin && m.status === "ACTIVE" ? `<button class="btn btn-soft-danger btn-sm" onclick="cancelSub(${m.id})">Cancel</button>` : ""}
                    </div>
                </td>
            </tr>
        `).join("");
    } catch (err) {
        showToast(err.message, "error");
    }
}

async function syncExpired() {
    try {
        const res = await apiFetch("/memberships/sync-expiry", { method: "POST" });
        showToast(`Synced expiry: ${res.expiredMarked} membership(s) marked EXPIRED`);
        loadMemberships();
    } catch (err) {
        showToast(err.message, "error");
    }
}

function populateSubPlans() {
    document.getElementById("sub-plan").innerHTML = plansCache
        .filter(p => p.active)
        .map(p => `<option value="${p.id}" data-days="${p.durationDays}" data-price="${p.price}">${escapeHtml(p.name)} — ${p.durationDays}d (${formatINR(p.price)})</option>`)
        .join("");
}

function openCreateSub() {
    document.getElementById("sub-modal-title").textContent = "Assign New Membership";
    document.getElementById("sub-mode").value = "create";
    document.getElementById("sub-member-group").classList.remove("hidden");
    document.getElementById("sub-member").innerHTML = membersCache
        .map(m => `<option value="${m.id}">#${m.id} ${escapeHtml(m.fullName)}</option>`).join("");
    populateSubPlans();
    document.getElementById("sub-start").value = todayISO();
    document.getElementById("sub-payment").value = "";
    document.getElementById("sub-ref").value = "";
    document.getElementById("sub-notes").value = "";
    previewExpiry();
    openModal("sub-modal");
}

function openRenewSub(memberId, memberName) {
    document.getElementById("sub-modal-title").textContent = `Renew Membership – ${memberName}`;
    document.getElementById("sub-mode").value = "renew";
    document.getElementById("sub-renew-member-id").value = memberId;
    document.getElementById("sub-member-group").classList.add("hidden");
    populateSubPlans();
    document.getElementById("sub-start").value = "";
    document.getElementById("sub-payment").value = "";
    document.getElementById("sub-ref").value = "";
    document.getElementById("sub-notes").value = "Membership renewal";
    previewExpiry();
    openModal("sub-modal");
}

function previewExpiry() {
    const sel = document.getElementById("sub-plan");
    const opt = sel.options[sel.selectedIndex];
    const startVal = document.getElementById("sub-start").value;
    const preview = document.getElementById("expiry-preview");
    if (!opt) return;
    const days = Number(opt.dataset.days);
    const price = Number(opt.dataset.price);
    if (!startVal) {
        preview.textContent = `Plan: ${formatINR(price)} for ${days} days. Leaving Start Date blank automatically starts after the current active plan ends (preserves history).`;
        return;
    }
    const dt = new Date(startVal + "T00:00:00");
    dt.setDate(dt.getDate() + (days - 1));
    const endISO = dt.toISOString().split("T")[0];
    preview.textContent = `Auto-calculated Expiry (inclusive ${days}-day policy): ${formatDate(endISO)} · Plan Price: ${formatINR(price)}`;
    if (!document.getElementById("sub-payment").value) {
        document.getElementById("sub-payment").placeholder = `Up to ${price} (leave 0 for Pending)`;
    }
}

document.getElementById("sub-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const mode = document.getElementById("sub-mode").value;
    const initPay = document.getElementById("sub-payment").value;
    const body = {
        planId: Number(document.getElementById("sub-plan").value),
        startDate: document.getElementById("sub-start").value || null,
        initialPayment: initPay ? Number(initPay) : null,
        paymentMethod: document.getElementById("sub-method").value,
        transactionReference: document.getElementById("sub-ref").value.trim() || null,
        notes: document.getElementById("sub-notes").value.trim() || null
    };
    try {
        if (mode === "renew") {
            const memberId = document.getElementById("sub-renew-member-id").value;
            await apiFetch(`/memberships/member/${memberId}/renew`, { method: "POST", body: JSON.stringify(body) });
            showToast("Membership renewed (new record created, history preserved)");
        } else {
            body.memberId = Number(document.getElementById("sub-member").value);
            await apiFetch("/memberships", { method: "POST", body: JSON.stringify(body) });
            showToast("Membership assigned successfully");
        }
        closeModal("sub-modal");
        loadMemberships();
    } catch (err) {
        showToast(err.message, "error");
    }
});

async function cancelSub(id) {
    if (!confirm("Cancel this subscription record?")) return;
    try {
        await apiFetch(`/memberships/${id}/cancel`, { method: "PUT" });
        showToast("Membership cancelled");
        loadMemberships();
    } catch (err) {
        showToast(err.message, "error");
    }
}

function openAddPlan() {
    document.getElementById("plan-modal-title").textContent = "Add Membership Plan";
    document.getElementById("plan-form").reset();
    document.getElementById("p-id").value = "";
    document.getElementById("p-active").value = "true";
    openModal("plan-modal");
}

function openEditPlan(id) {
    const p = plansCache.find(x => x.id === id);
    if (!p) return;
    document.getElementById("plan-modal-title").textContent = `Edit Plan – ${p.name}`;
    document.getElementById("p-id").value = p.id;
    document.getElementById("p-name").value = p.name;
    document.getElementById("p-days").value = p.durationDays;
    document.getElementById("p-price").value = p.price;
    document.getElementById("p-active").value = String(p.active);
    document.getElementById("p-desc").value = p.description || "";
    openModal("plan-modal");
}

document.getElementById("plan-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = document.getElementById("p-id").value;
    const payload = {
        name: document.getElementById("p-name").value.trim(),
        durationDays: Number(document.getElementById("p-days").value),
        price: Number(document.getElementById("p-price").value),
        description: document.getElementById("p-desc").value.trim(),
        active: document.getElementById("p-active").value === "true"
    };
    try {
        if (id) {
            await apiFetch(`/membership-plans/${id}`, { method: "PUT", body: JSON.stringify(payload) });
            showToast("Plan updated");
        } else {
            await apiFetch("/membership-plans", { method: "POST", body: JSON.stringify(payload) });
            showToast("Plan created");
        }
        closeModal("plan-modal");
        loadPlans();
    } catch (err) {
        showToast(err.message, "error");
    }
});

async function deactivatePlan(id) {
    if (!confirm("Retire this plan? Existing subscriptions keep their snapshot price.")) return;
    try {
        await apiFetch(`/membership-plans/${id}`, { method: "DELETE" });
        showToast("Plan deactivated");
        loadPlans();
    } catch (err) {
        showToast(err.message, "error");
    }
}
