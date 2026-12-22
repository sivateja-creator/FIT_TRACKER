const user = renderAppLayout("members.html", "Member Management", "Register, update, search, and deactivate PowerFit members", ["ADMIN", "RECEPTIONIST", "TRAINER"]);
const canEdit = user && (user.role === "ADMIN" || user.role === "RECEPTIONIST");
const isAdmin = user && user.role === "ADMIN";
let cachedMembers = [];

if (user) {
    if (canEdit) {
        document.getElementById("topbar-actions").innerHTML = `
            <button class="btn btn-primary btn-sm" onclick="openAddMember()">+ Register Member</button>
        `;
    }
    document.getElementById("member-search").addEventListener("keydown", e => {
        if (e.key === "Enter") loadMembers();
    });
    document.getElementById("member-status-filter").addEventListener("change", loadMembers);
    loadMembers();
}

async function loadMembers() {
    const search = document.getElementById("member-search").value.trim();
    const status = document.getElementById("member-status-filter").value;
    const params = new URLSearchParams();
    if (search) params.set("search", search);
    if (status) params.set("status", status);
    const qs = params.toString() ? `?${params.toString()}` : "";

    try {
        cachedMembers = await apiFetch(`/members${qs}`);
        document.getElementById("member-count").textContent = `${cachedMembers.length} member(s)`;
        const tbody = document.getElementById("members-tbody");
        if (!cachedMembers.length) {
            tbody.innerHTML = `<tr><td colspan="8" class="empty-state">No members match your filter.</td></tr>`;
            return;
        }
        tbody.innerHTML = cachedMembers.map(m => `
            <tr>
                <td><strong>#${m.id}</strong></td>
                <td>
                    <strong>${escapeHtml(m.fullName)}</strong>
                    <div class="text-muted" style="font-size:0.78rem">${escapeHtml(m.email)}</div>
                </td>
                <td>${escapeHtml(m.phone)}</td>
                <td>${m.bmi ? `<strong>${m.bmi}</strong>` : "—"}</td>
                <td>
                    ${m.activePlanName ? `<strong>${escapeHtml(m.activePlanName)}</strong><div class="text-muted" style="font-size:0.76rem">Exp: ${formatDate(m.activePlanExpiry)}</div>` : `<span class="text-muted">No plan</span>`}
                </td>
                <td>${escapeHtml(m.assignedTrainerName || "—")}</td>
                <td>${statusBadge(m.status)} ${m.membershipStatus === "EXPIRED" ? statusBadge("EXPIRED") : ""}</td>
                <td>
                    <div class="action-group">
                        <button class="btn btn-soft-blue btn-sm" onclick="viewMember(${m.id})">View</button>
                        ${canEdit ? `<button class="btn btn-outline btn-sm" onclick="openEditMember(${m.id})">Edit</button>` : ""}
                        ${isAdmin && m.status === "ACTIVE" ? `<button class="btn btn-soft-danger btn-sm" onclick="deactivateMember(${m.id})">Deactivate</button>` : ""}
                        ${canEdit && m.status === "INACTIVE" ? `<button class="btn btn-soft-primary btn-sm" onclick="reactivateMember(${m.id})">Reactivate</button>` : ""}
                    </div>
                </td>
            </tr>
        `).join("");
    } catch (err) {
        showToast(err.message, "error");
    }
}

function openAddMember() {
    document.getElementById("member-modal-title").textContent = "Register New Member";
    document.getElementById("member-form").reset();
    document.getElementById("m-id").value = "";
    document.getElementById("m-joining").value = todayISO();
    document.getElementById("m-status").value = "ACTIVE";
    openModal("member-modal");
}

function openEditMember(id) {
    const m = cachedMembers.find(x => x.id === id);
    if (!m) return;
    document.getElementById("member-modal-title").textContent = `Edit Member #${m.id}`;
    document.getElementById("m-id").value = m.id;
    document.getElementById("m-name").value = m.fullName;
    document.getElementById("m-email").value = m.email;
    document.getElementById("m-phone").value = m.phone;
    document.getElementById("m-gender").value = m.gender || "MALE";
    document.getElementById("m-dob").value = m.dateOfBirth || "";
    document.getElementById("m-joining").value = m.joiningDate || todayISO();
    document.getElementById("m-height").value = m.height || "";
    document.getElementById("m-weight").value = m.weight || "";
    document.getElementById("m-emergency").value = m.emergencyContact || "";
    document.getElementById("m-status").value = m.status;
    document.getElementById("m-address").value = m.address || "";
    openModal("member-modal");
}

async function viewMember(id) {
    const m = cachedMembers.find(x => x.id === id);
    if (!m) return;
    const body = document.getElementById("member-detail-body");
    body.innerHTML = `
        <div class="receipt-row"><span>Member ID</span><strong>#${m.id}</strong></div>
        <div class="receipt-row"><span>Full Name</span><strong>${escapeHtml(m.fullName)}</strong></div>
        <div class="receipt-row"><span>Email</span><strong>${escapeHtml(m.email)}</strong></div>
        <div class="receipt-row"><span>Phone</span><strong>${escapeHtml(m.phone)}</strong></div>
        <div class="receipt-row"><span>Gender / DOB</span><strong>${escapeHtml(m.gender || "—")} · ${formatDate(m.dateOfBirth)}</strong></div>
        <div class="receipt-row"><span>Joining Date</span><strong>${formatDate(m.joiningDate)}</strong></div>
        <div class="receipt-row"><span>Height / Weight / BMI</span><strong>${m.height || "—"} cm / ${m.weight || "—"} kg / BMI ${m.bmi || "—"}</strong></div>
        <div class="receipt-row"><span>Emergency Contact</span><strong>${escapeHtml(m.emergencyContact || "—")}</strong></div>
        <div class="receipt-row"><span>Address</span><strong>${escapeHtml(m.address || "—")}</strong></div>
        <div class="receipt-row"><span>Current Plan</span><strong>${escapeHtml(m.activePlanName || "None")} (${formatDate(m.activePlanExpiry)})</strong></div>
        <div class="receipt-row" style="border:none"><span>Assigned Trainer</span><strong>${escapeHtml(m.assignedTrainerName || "Unassigned")}</strong></div>
    `;
    openModal("member-detail-modal");
}

document.getElementById("member-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = document.getElementById("m-id").value;
    const payload = {
        fullName: document.getElementById("m-name").value.trim(),
        email: document.getElementById("m-email").value.trim(),
        phone: document.getElementById("m-phone").value.trim(),
        gender: document.getElementById("m-gender").value,
        dateOfBirth: document.getElementById("m-dob").value || null,
        joiningDate: document.getElementById("m-joining").value || null,
        height: document.getElementById("m-height").value ? Number(document.getElementById("m-height").value) : null,
        weight: document.getElementById("m-weight").value ? Number(document.getElementById("m-weight").value) : null,
        emergencyContact: document.getElementById("m-emergency").value.trim() || null,
        status: document.getElementById("m-status").value,
        address: document.getElementById("m-address").value.trim() || null
    };

    try {
        if (id) {
            await apiFetch(`/members/${id}`, { method: "PUT", body: JSON.stringify(payload) });
            showToast("Member updated successfully");
        } else {
            await apiFetch("/members", { method: "POST", body: JSON.stringify(payload) });
            showToast("Member registered successfully");
        }
        closeModal("member-modal");
        loadMembers();
    } catch (err) {
        showToast(err.message, "error");
    }
});

async function deactivateMember(id) {
    if (!confirm("Deactivate this member? Historical payments and attendance records will be preserved.")) return;
    try {
        await apiFetch(`/members/${id}`, { method: "DELETE" });
        showToast("Member deactivated (soft delete)");
        loadMembers();
    } catch (err) {
        showToast(err.message, "error");
    }
}

async function reactivateMember(id) {
    try {
        await apiFetch(`/members/${id}/reactivate`, { method: "PUT" });
        showToast("Member reactivated");
        loadMembers();
    } catch (err) {
        showToast(err.message, "error");
    }
}
