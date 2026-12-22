const user = renderAppLayout("trainers.html", "Trainers & Assignments", "Manage trainers, rosters, and departing-coach reassignments", ["ADMIN", "RECEPTIONIST", "TRAINER"]);
const isAdmin = user && user.role === "ADMIN";
const canAssign = user && (user.role === "ADMIN" || user.role === "RECEPTIONIST");
let trainersCache = [];
let membersCache = [];

if (user) {
    let acts = "";
    if (canAssign) acts += `<button class="btn btn-outline btn-sm" onclick="openAssignModal()">+ Assign Trainer</button>`;
    if (isAdmin) acts += `<button class="btn btn-primary btn-sm" onclick="openAddTrainer()">+ Add Trainer</button>`;
    document.getElementById("topbar-actions").innerHTML = acts;
    refreshAll();
}

async function refreshAll() {
    try {
        const [trainers, assignments, members] = await Promise.all([
            apiFetch("/trainers"),
            apiFetch("/trainers/assignments"),
            apiFetch("/members")
        ]);
        trainersCache = trainers;
        membersCache = members;

        document.getElementById("trainers-tbody").innerHTML = trainers.map(t => `
            <tr>
                <td><strong>#${t.id}</strong></td>
                <td>
                    <strong>${escapeHtml(t.name)}</strong>
                    <div class="text-muted" style="font-size:0.78rem">${escapeHtml(t.email)} · ${escapeHtml(t.phone)}</div>
                </td>
                <td><span class="badge badge-info">${escapeHtml(t.specialization)}</span></td>
                <td>${t.experienceYears} yrs</td>
                <td>${escapeHtml(t.availability || "—")}</td>
                <td><strong>${t.activeMemberCount}</strong> member(s)</td>
                <td>${statusBadge(t.status)}</td>
                <td>
                    <div class="action-group">
                        ${isAdmin ? `<button class="btn btn-outline btn-sm" onclick="openEditTrainer(${t.id})">Edit</button>` : ""}
                        ${isAdmin && t.activeMemberCount > 0 ? `<button class="btn btn-soft-amber btn-sm" onclick="openReassign(${t.id})">Reassign</button>` : ""}
                        ${isAdmin && t.status === "ACTIVE" ? `<button class="btn btn-soft-danger btn-sm" onclick="deactivateTrainer(${t.id})">Deactivate</button>` : ""}
                    </div>
                </td>
            </tr>
        `).join("") || `<tr><td colspan="8" class="empty-state">No trainers registered.</td></tr>`;

        document.getElementById("assignment-count").textContent = `${assignments.length} active assignment(s)`;
        document.getElementById("assignments-tbody").innerHTML = assignments.map(a => `
            <tr>
                <td><strong>${escapeHtml(a.memberName)}</strong><div class="text-muted" style="font-size:0.76rem">${escapeHtml(a.memberEmail)}</div></td>
                <td><strong>${escapeHtml(a.trainerName)}</strong></td>
                <td><span class="badge badge-purple">${escapeHtml(a.specialization)}</span></td>
                <td>${formatDate(a.startDate)}</td>
                <td>${escapeHtml(a.notes || "—")}</td>
                <td>${statusBadge(a.status)}</td>
            </tr>
        `).join("") || `<tr><td colspan="6" class="empty-state">No active assignments.</td></tr>`;
    } catch (err) {
        showToast(err.message, "error");
    }
}

function openAddTrainer() {
    document.getElementById("trainer-modal-title").textContent = "Add Trainer";
    document.getElementById("trainer-form").reset();
    document.getElementById("t-id").value = "";
    document.getElementById("t-joining").value = todayISO();
    openModal("trainer-modal");
}

function openEditTrainer(id) {
    const t = trainersCache.find(x => x.id === id);
    if (!t) return;
    document.getElementById("trainer-modal-title").textContent = `Edit Trainer #${t.id}`;
    document.getElementById("t-id").value = t.id;
    document.getElementById("t-name").value = t.name;
    document.getElementById("t-email").value = t.email;
    document.getElementById("t-phone").value = t.phone;
    document.getElementById("t-spec").value = t.specialization;
    document.getElementById("t-exp").value = t.experienceYears;
    document.getElementById("t-salary").value = t.salary;
    document.getElementById("t-joining").value = t.joiningDate || todayISO();
    document.getElementById("t-status").value = t.status;
    document.getElementById("t-avail").value = t.availability || "";
    openModal("trainer-modal");
}

document.getElementById("trainer-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = document.getElementById("t-id").value;
    const payload = {
        name: document.getElementById("t-name").value.trim(),
        email: document.getElementById("t-email").value.trim(),
        phone: document.getElementById("t-phone").value.trim(),
        specialization: document.getElementById("t-spec").value,
        experienceYears: Number(document.getElementById("t-exp").value || 0),
        salary: Number(document.getElementById("t-salary").value || 0),
        joiningDate: document.getElementById("t-joining").value || null,
        availability: document.getElementById("t-avail").value.trim(),
        status: document.getElementById("t-status").value
    };
    try {
        if (id) {
            await apiFetch(`/trainers/${id}`, { method: "PUT", body: JSON.stringify(payload) });
            showToast("Trainer updated");
        } else {
            await apiFetch("/trainers", { method: "POST", body: JSON.stringify(payload) });
            showToast("Trainer added");
        }
        closeModal("trainer-modal");
        refreshAll();
    } catch (err) {
        showToast(err.message, "error");
    }
});

async function deactivateTrainer(id) {
    if (!confirm("Deactivate this trainer? You can reassign their active members afterwards.")) return;
    try {
        await apiFetch(`/trainers/${id}`, { method: "DELETE" });
        showToast("Trainer deactivated");
        refreshAll();
    } catch (err) {
        showToast(err.message, "error");
    }
}

function openAssignModal() {
    document.getElementById("a-member").innerHTML = membersCache
        .filter(m => m.status === "ACTIVE")
        .map(m => `<option value="${m.id}">#${m.id} ${escapeHtml(m.fullName)}</option>`).join("");
    document.getElementById("a-trainer").innerHTML = trainersCache
        .filter(t => t.status === "ACTIVE")
        .map(t => `<option value="${t.id}">${escapeHtml(t.name)} (${escapeHtml(t.specialization)})</option>`).join("");
    document.getElementById("a-start").value = todayISO();
    document.getElementById("a-end").value = "";
    document.getElementById("a-notes").value = "";
    openModal("assign-modal");
}

document.getElementById("assign-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        await apiFetch("/trainers/assign", {
            method: "POST",
            body: JSON.stringify({
                memberId: Number(document.getElementById("a-member").value),
                trainerId: Number(document.getElementById("a-trainer").value),
                startDate: document.getElementById("a-start").value || null,
                endDate: document.getElementById("a-end").value || null,
                notes: document.getElementById("a-notes").value.trim() || null
            })
        });
        showToast("Primary trainer assigned");
        closeModal("assign-modal");
        refreshAll();
    } catch (err) {
        showToast(err.message, "error");
    }
});

function openReassign(oldId) {
    const oldTrainer = trainersCache.find(t => t.id === oldId);
    document.getElementById("ra-old-id").value = oldId;
    document.getElementById("ra-desc").textContent = `Move all ${oldTrainer.activeMemberCount} active member(s) from ${oldTrainer.name} to another active trainer.`;
    document.getElementById("ra-new-id").innerHTML = trainersCache
        .filter(t => t.status === "ACTIVE" && t.id !== oldId)
        .map(t => `<option value="${t.id}">${escapeHtml(t.name)} (${escapeHtml(t.specialization)})</option>`).join("");
    document.getElementById("ra-notes").value = `Reassigned from ${oldTrainer.name}`;
    openModal("reassign-modal");
}

document.getElementById("reassign-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const oldId = document.getElementById("ra-old-id").value;
    try {
        const res = await apiFetch(`/trainers/${oldId}/reassign-members`, {
            method: "POST",
            body: JSON.stringify({
                newTrainerId: Number(document.getElementById("ra-new-id").value),
                notes: document.getElementById("ra-notes").value.trim()
            })
        });
        showToast(`Reassigned ${res.reassignedCount} member(s) successfully`);
        closeModal("reassign-modal");
        refreshAll();
    } catch (err) {
        showToast(err.message, "error");
    }
});
