const user = renderAppLayout("reports.html", "Reports & Analytics", "Generate, print & export PowerFit management reports", ["ADMIN", "RECEPTIONIST"]);
let activeReport = "daily-attendance";
let lastExport = { filename: "report.csv", headers: [], rows: [] };

if (user) {
    if (user.role !== "ADMIN") {
        document.getElementById("tab-rev").classList.add("hidden");
    }
    selectReport("daily-attendance");
}

function selectReport(name) {
    activeReport = name;
    document.querySelectorAll("#report-tabs .tab-btn").forEach(btn => {
        btn.classList.toggle("active", btn.dataset.report === name);
    });
    renderControls();
    runReport();
}

function renderControls() {
    const ctrl = document.getElementById("report-controls");
    const now = new Date();
    const ym = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}`;

    if (activeReport === "daily-attendance") {
        ctrl.innerHTML = `
            <div class="toolbar-left">
                <label class="text-muted" style="font-size:0.84rem;font-weight:600">Date:</label>
                <input id="rpt-date" type="date" class="form-control" style="max-width:180px" value="${todayISO()}">
                <button class="btn btn-primary btn-sm" onclick="runReport()">Generate</button>
            </div>`;
    } else if (activeReport === "monthly-attendance" || activeReport === "monthly-revenue") {
        ctrl.innerHTML = `
            <div class="toolbar-left">
                <label class="text-muted" style="font-size:0.84rem;font-weight:600">Month:</label>
                <input id="rpt-month" type="month" class="form-control" style="max-width:180px" value="${ym}">
                <button class="btn btn-primary btn-sm" onclick="runReport()">Generate</button>
            </div>`;
    } else {
        ctrl.innerHTML = `<div class="toolbar-left"><button class="btn btn-outline btn-sm" onclick="runReport()">↻ Refresh Live Report</button></div>`;
    }
}

async function runReport() {
    const wrap = document.getElementById("report-table-wrap");
    const summary = document.getElementById("report-summary");
    summary.innerHTML = "";
    wrap.innerHTML = `<div class="empty-state">Generating report...</div>`;

    try {
        if (activeReport === "daily-attendance") {
            const date = document.getElementById("rpt-date").value || todayISO();
            const rows = await apiFetch(`/reports/daily-attendance?date=${date}`);
            summary.innerHTML = `<div class="callout green">Total check-ins on <strong>${formatDate(date)}</strong>: <strong>${rows.length}</strong></div>`;
            const headers = ["ID", "Member", "Date", "Check-In", "Check-Out", "Duration (min)", "Status"];
            const dataRows = rows.map(a => [a.id, a.memberName, formatDate(a.attendanceDate), formatTime(a.checkInTime), formatTime(a.checkOutTime), a.durationMinutes ?? "", a.status]);
            renderTable(headers, dataRows, "daily-attendance.csv");
        } else if (activeReport === "monthly-attendance") {
            const [year, month] = (document.getElementById("rpt-month").value || todayISO().slice(0, 7)).split("-");
            const r = await apiFetch(`/reports/monthly-attendance?year=${year}&month=${month}`);
            summary.innerHTML = `<div class="callout green">Visits: <strong>${r.totalVisits}</strong> · Unique Members: <strong>${r.uniqueMembers}</strong></div>`;
            const headers = ["Member ID", "Member Name", "Total Visits This Month"];
            const dataRows = r.perMemberCounts.map(c => [c.memberId, c.memberName, c.visitCount]);
            renderTable(headers, dataRows, `monthly-attendance-${year}-${month}.csv`);
        } else if (activeReport === "monthly-revenue") {
            const [year, month] = (document.getElementById("rpt-month").value || todayISO().slice(0, 7)).split("-");
            const r = await apiFetch(`/reports/monthly-revenue?year=${year}&month=${month}`);
            summary.innerHTML = `
                <div class="kpi-grid" style="grid-template-columns:repeat(3,minmax(0,1fr));margin:0">
                    <div class="kpi-card"><div><div class="kpi-label">Gross Payments</div><div class="kpi-value">${formatINR(r.grossPayments)}</div></div><div class="kpi-icon kpi-blue">₹</div></div>
                    <div class="kpi-card"><div><div class="kpi-label">Refunds</div><div class="kpi-value text-danger">${formatINR(r.refunds)}</div></div><div class="kpi-icon kpi-red">↩</div></div>
                    <div class="kpi-card"><div><div class="kpi-label">Net Revenue (${r.label})</div><div class="kpi-value text-success">${formatINR(r.netRevenue)}</div></div><div class="kpi-icon kpi-green">✓</div></div>
                </div>`;
            renderTable(["Period", "Gross Payments", "Refunds", "Net Revenue"], [[r.label, r.grossPayments, r.refunds, r.netRevenue]], `revenue-${year}-${month}.csv`);
        } else if (activeReport === "active-members") {
            const rows = await apiFetch("/reports/active-members");
            summary.innerHTML = `<div class="callout green">Total Active Members with valid plans: <strong>${rows.length}</strong></div>`;
            renderTable(["ID", "Name", "Email", "Phone", "Plan", "Expiry", "Trainer"],
                rows.map(m => [m.id, m.fullName, m.email, m.phone, m.activePlanName || "", formatDate(m.activePlanExpiry), m.assignedTrainerName || "Unassigned"]),
                "active-members.csv");
        } else if (activeReport === "expired-memberships") {
            const rows = await apiFetch("/reports/expired-memberships");
            summary.innerHTML = `<div class="callout warn">Expired Membership Records: <strong>${rows.length}</strong></div>`;
            renderTable(["Sub ID", "Member", "Plan", "Start", "Expiry", "Paid", "Balance"],
                rows.map(m => [m.id, m.memberName, m.planName, formatDate(m.startDate), formatDate(m.endDate), m.paidAmount, m.balanceAmount]),
                "expired-memberships.csv");
        } else if (activeReport === "trainer-wise") {
            const rows = await apiFetch("/reports/trainer-wise-members");
            renderTable(["Trainer ID", "Trainer", "Specialization", "Status", "Assigned Count", "Members"],
                rows.map(t => [t.trainerId, t.trainerName, t.specialization, t.status, t.assignedCount, t.memberNames.join(", ")]),
                "trainer-wise-members.csv");
        } else if (activeReport === "pending-payments") {
            const rows = await apiFetch("/reports/pending-payments");
            const totalDue = rows.reduce((s, r) => s + Number(r.balanceAmount || 0), 0);
            summary.innerHTML = `<div class="callout warn">Pending Balance Across ${rows.length} Subscription(s): <strong>${formatINR(totalDue)}</strong></div>`;
            renderTable(["Sub ID", "Member", "Plan", "Price", "Paid", "Balance Due", "Payment Status"],
                rows.map(m => [m.id, m.memberName, m.planName, m.planPrice, m.paidAmount, m.balanceAmount, m.paymentStatus]),
                "pending-payments.csv");
        }
    } catch (err) {
        wrap.innerHTML = `<div class="callout warn">${escapeHtml(err.message)}</div>`;
    }
}

function renderTable(headers, rows, filename) {
    lastExport = { filename, headers, rows };
    const wrap = document.getElementById("report-table-wrap");
    if (!rows.length) {
        wrap.innerHTML = `<div class="empty-state">No records found for this report.</div>`;
        return;
    }
    wrap.innerHTML = `
        <table class="data-table">
            <thead><tr>${headers.map(h => `<th>${escapeHtml(h)}</th>`).join("")}</tr></thead>
            <tbody>${rows.map(r => `<tr>${r.map(c => `<td>${escapeHtml(c)}</td>`).join("")}</tr>`).join("")}</tbody>
        </table>
    `;
}

function exportCurrentCSV() {
    if (!lastExport.rows.length) {
        showToast("No report data to export", "warning");
        return;
    }
    downloadCSV(lastExport.filename, lastExport.headers, lastExport.rows);
    showToast(`Exported ${lastExport.filename}`);
}
