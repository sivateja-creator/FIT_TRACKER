const user = renderAppLayout("attendance.html", "Attendance Management", "Daily check-in/out with membership validation & audit trail", ["ADMIN", "RECEPTIONIST", "TRAINER"]);
const canWrite = user && (user.role === "ADMIN" || user.role === "RECEPTIONIST");

if (user) {
    if (!canWrite) {
        document.getElementById("checkin-panel").classList.add("hidden");
        document.getElementById("tab-audit").classList.add("hidden");
    }
    const today = todayISO();
    document.getElementById("ci-date").value = today;
    document.getElementById("filter-date").value = today;
    initAttendance();
}

function switchAttTab(tab) {
    document.getElementById("tab-daily").classList.toggle("active", tab === "daily");
    document.getElementById("tab-audit").classList.toggle("active", tab === "audit");
    document.getElementById("panel-daily").classList.toggle("hidden", tab !== "daily");
    document.getElementById("panel-audit").classList.toggle("hidden", tab !== "audit");
    if (tab === "audit") loadAuditLogs();
}

async function initAttendance() {
    if (canWrite) {
        try {
            const members = await apiFetch("/members");
            document.getElementById("ci-member").innerHTML = members
                .map(m => `<option value="${m.id}">#${m.id} ${escapeHtml(m.fullName)} (${escapeHtml(m.activePlanName || "No Plan")} - ${m.membershipStatus})</option>`)
                .join("");
        } catch (err) { showToast(err.message, "error"); }
    }
    loadDaily();
}

async function loadDaily() {
    const date = document.getElementById("filter-date").value || todayISO();
    try {
        const rows = await apiFetch(`/attendance/daily?date=${date}`);
        document.getElementById("att-count").textContent = `${rows.length} visit(s) on ${formatDate(date)}`;
        const tbody = document.getElementById("att-tbody");
        if (!rows.length) {
            tbody.innerHTML = `<tr><td colspan="8" class="empty-state">No attendance records on ${formatDate(date)}.</td></tr>`;
            return;
        }
        tbody.innerHTML = rows.map(a => `
            <tr>
                <td><strong>#${a.id}</strong></td>
                <td><strong>${escapeHtml(a.memberName)}</strong><div class="text-muted" style="font-size:0.75rem">Member #${a.memberId}</div></td>
                <td>${formatDate(a.attendanceDate)}</td>
                <td>${formatTime(a.checkInTime)}</td>
                <td>${formatTime(a.checkOutTime)}</td>
                <td>${a.durationMinutes != null ? a.durationMinutes + " min" : "—"}</td>
                <td>
                    ${statusBadge(a.status)}
                    ${a.correctionReason ? `<div class="text-muted" style="font-size:0.72rem" title="${escapeHtml(a.correctionReason)}">Edited by ${escapeHtml(a.correctedBy)}</div>` : ""}
                </td>
                <td>
                    <div class="action-group">
                        ${canWrite && !a.checkOutTime ? `<button class="btn btn-soft-primary btn-sm" onclick="checkOut(${a.id})">Check Out</button>` : ""}
                        ${canWrite ? `<button class="btn btn-soft-amber btn-sm" onclick="openCorrect(${a.id}, '${escapeHtml(a.memberName)}', '${a.checkInTime}')">Correct</button>` : ""}
                    </div>
                </td>
            </tr>
        `).join("");
    } catch (err) {
        showToast(err.message, "error");
    }
}

document.getElementById("checkin-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const timeVal = document.getElementById("ci-time").value;
    try {
        await apiFetch("/attendance/check-in", {
            method: "POST",
            body: JSON.stringify({
                memberId: Number(document.getElementById("ci-member").value),
                date: document.getElementById("ci-date").value,
                checkInTime: timeVal ? `${timeVal}:00` : null
            })
        });
        showToast("Member checked in successfully!");
        document.getElementById("filter-date").value = document.getElementById("ci-date").value;
        loadDaily();
    } catch (err) {
        showToast(err.message, "error");
    }
});

async function checkOut(id) {
    try {
        await apiFetch(`/attendance/${id}/check-out`, { method: "PUT", body: JSON.stringify({}) });
        showToast("Member checked out");
        loadDaily();
    } catch (err) {
        showToast(err.message, "error");
    }
}

function openCorrect(id, name, inTime) {
    document.getElementById("corr-id").value = id;
    document.getElementById("corr-info").textContent = `Correcting attendance #${id} for ${name} (checked in at ${formatTime(inTime)}). This creates an immutable audit log.`;
    document.getElementById("corr-time").value = "";
    document.getElementById("corr-reason").value = "";
    openModal("correct-modal");
}

document.getElementById("correct-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = document.getElementById("corr-id").value;
    try {
        await apiFetch(`/attendance/${id}/correct`, {
            method: "PUT",
            body: JSON.stringify({
                checkOutTime: `${document.getElementById("corr-time").value}:00`,
                reason: document.getElementById("corr-reason").value.trim()
            })
        });
        showToast("Attendance corrected and audit log saved");
        closeModal("correct-modal");
        loadDaily();
    } catch (err) {
        showToast(err.message, "error");
    }
});

async function loadAuditLogs() {
    try {
        const logs = await apiFetch("/attendance/audit-logs");
        const tbody = document.getElementById("audit-tbody");
        if (!logs.length) {
            tbody.innerHTML = `<tr><td colspan="7" class="empty-state">No corrections have been logged yet.</td></tr>`;
            return;
        }
        tbody.innerHTML = logs.map(l => `
            <tr>
                <td><strong>#${l.id}</strong></td>
                <td>${escapeHtml(l.memberName)}</td>
                <td>${formatDate(l.attendanceDate)}</td>
                <td>${formatTime(l.previousCheckOut)}</td>
                <td><strong>${formatTime(l.newCheckOut)}</strong></td>
                <td>${escapeHtml(l.correctedBy)}</td>
                <td>${escapeHtml(l.reason)}</td>
            </tr>
        `).join("");
    } catch (err) {
        showToast(err.message, "error");
    }
}
