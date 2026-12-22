const user = renderAppLayout("dashboard.html", "Dashboard", "Real-time PowerFit Fitness Center performance");

if (user) {
    if (user.role === "MEMBER" && user.memberId) {
        loadMemberPortal(user.memberId);
    } else {
        loadStaffDashboard();
    }
}

async function loadStaffDashboard() {
    const actions = document.getElementById("topbar-actions");
    if (user.role === "ADMIN" || user.role === "RECEPTIONIST") {
        actions.innerHTML = `
            <a href="attendance.html" class="btn btn-outline btn-sm">+ Check-In</a>
            <a href="members.html" class="btn btn-primary btn-sm">+ Register Member</a>
        `;
    }

    const container = document.getElementById("dashboard-content");
    try {
        const d = await apiFetch("/dashboard/summary");
        const maxRev = Math.max(1, ...d.revenueTrend.map(p => Number(p.netRevenue || 0)));
        const planEntries = Object.entries(d.planDistribution || {});
        const totalActivePlans = Math.max(1, planEntries.reduce((s, [, v]) => s + v, 0));

        const revBars = d.revenueTrend.map(p => {
            const val = Number(p.netRevenue || 0);
            const pct = Math.max(4, Math.round((val / maxRev) * 100));
            return `
                <div class="bar-col">
                    <span class="bar-val">${val > 0 ? "₹" + Math.round(val / 1000) + "k" : "₹0"}</span>
                    <div class="bar-fill" style="height:${pct}%" title="${p.label}: ${formatINR(val)}"></div>
                    <span class="bar-label">${p.label.split(" ")[0]}</span>
                </div>
            `;
        }).join("");

        const colors = ["#10b981", "#3b82f6", "#8b5cf6", "#f59e0b", "#ef4444"];
        const planBars = planEntries.length
            ? planEntries.map(([name, count], idx) => {
                const pct = Math.round((count / totalActivePlans) * 100);
                return `
                    <div class="dist-row">
                        <div class="dist-head">
                            <span>${escapeHtml(name)}</span>
                            <span>${count} members (${pct}%)</span>
                        </div>
                        <div class="dist-track">
                            <div class="dist-bar" style="width:${pct}%;background:${colors[idx % colors.length]}"></div>
                        </div>
                    </div>
                `;
            }).join("")
            : `<div class="empty-state">No active subscriptions yet.</div>`;

        const recentRows = (d.recentMembers || []).map(m => `
            <tr>
                <td><strong>#${m.id}</strong></td>
                <td>
                    <strong>${escapeHtml(m.fullName)}</strong>
                    <div class="text-muted" style="font-size:0.78rem">${escapeHtml(m.email)}</div>
                </td>
                <td>${escapeHtml(m.phone)}</td>
                <td>${escapeHtml(m.activePlanName || "Unassigned")}</td>
                <td>${formatDate(m.joiningDate)}</td>
                <td>${statusBadge(m.membershipStatus || m.status)}</td>
            </tr>
        `).join("");

        container.innerHTML = `
            ${d.expiringSoonCount > 0 ? `
                <div class="callout warn">
                    <strong>Heads up:</strong> ${d.expiringSoonCount} active membership(s) expire within the next 7 days.
                    <a href="memberships.html" style="text-decoration:underline;font-weight:700;margin-left:6px">Review & Renew →</a>
                </div>` : ""}

            <div class="kpi-grid">
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Total Members</div>
                        <div class="kpi-value">${d.totalMembers}</div>
                        <div class="kpi-sub">${d.activeMembers} active · ${d.expiredMembers} expired/no plan</div>
                    </div>
                    <div class="kpi-icon kpi-blue">👥</div>
                </div>
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Active Memberships</div>
                        <div class="kpi-value text-success">${d.activeMembers}</div>
                        <div class="kpi-sub">Valid subscriptions today</div>
                    </div>
                    <div class="kpi-icon kpi-green">✓</div>
                </div>
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Expired / Inactive</div>
                        <div class="kpi-value text-danger">${d.expiredMembers}</div>
                        <div class="kpi-sub">Eligible for renewal</div>
                    </div>
                    <div class="kpi-icon kpi-red">!</div>
                </div>
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Total Trainers</div>
                        <div class="kpi-value">${d.totalTrainers}</div>
                        <div class="kpi-sub">Active coaching staff</div>
                    </div>
                    <div class="kpi-icon kpi-purple">🏋️</div>
                </div>
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Today's Attendance</div>
                        <div class="kpi-value">${d.todayAttendance}</div>
                        <div class="kpi-sub">Check-ins recorded today</div>
                    </div>
                    <div class="kpi-icon kpi-blue">🕒</div>
                </div>
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Monthly Revenue</div>
                        <div class="kpi-value text-success">${formatINR(d.monthlyRevenue)}</div>
                        <div class="kpi-sub">Prev month: ${formatINR(d.previousMonthRevenue)}</div>
                    </div>
                    <div class="kpi-icon kpi-green">₹</div>
                </div>
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Pending Payments</div>
                        <div class="kpi-value text-warning">${formatINR(d.pendingPayments)}</div>
                        <div class="kpi-sub">Remaining partial balances</div>
                    </div>
                    <div class="kpi-icon kpi-amber">⧗</div>
                </div>
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Expiring in 7 Days</div>
                        <div class="kpi-value">${d.expiringSoonCount}</div>
                        <div class="kpi-sub">Follow-up renewal reminders</div>
                    </div>
                    <div class="kpi-icon kpi-red">📅</div>
                </div>
            </div>

            <div class="grid-2">
                <div class="panel">
                    <div class="panel-header">
                        <h3>6-Month Net Revenue Trend</h3>
                        <a href="reports.html" class="btn btn-outline btn-sm">Full Reports</a>
                    </div>
                    <div class="panel-body">
                        <div class="bar-chart">${revBars}</div>
                    </div>
                </div>
                <div class="panel">
                    <div class="panel-header">
                        <h3>Active Plan Distribution</h3>
                        <a href="memberships.html" class="btn btn-outline btn-sm">Manage Plans</a>
                    </div>
                    <div class="panel-body">
                        <div class="dist-list">${planBars}</div>
                    </div>
                </div>
            </div>

            <div class="panel">
                <div class="panel-header">
                    <h3>Recently Registered Members</h3>
                    <a href="members.html" class="btn btn-outline btn-sm">View All Members</a>
                </div>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Member</th>
                                <th>Phone</th>
                                <th>Plan</th>
                                <th>Joined</th>
                                <th>Status</th>
                            </tr>
                        </thead>
                        <tbody>${recentRows || `<tr><td colspan="6" class="empty-state">No members yet.</td></tr>`}</tbody>
                    </table>
                </div>
            </div>
        `;
    } catch (err) {
        container.innerHTML = `<div class="callout warn">Failed to load dashboard: ${escapeHtml(err.message)}</div>`;
    }
}

async function loadMemberPortal(memberId) {
    document.getElementById("page-title").textContent = "My Fitness Portal";
    document.getElementById("page-subtitle").textContent = "Personal membership, payments, trainer & workout summary";
    const container = document.getElementById("dashboard-content");

    try {
        const [portal, payHistory, attHistory] = await Promise.all([
            apiFetch(`/dashboard/member-portal/${memberId}`),
            apiFetch(`/payments/member/${memberId}`),
            apiFetch(`/attendance/member/${memberId}`)
        ]);

        const ms = portal.currentMembership;
        const ta = portal.trainerAssignment;

        const workoutsHtml = (portal.workouts || []).length
            ? portal.workouts.map(w => `
                <div class="workout-card">
                    <div style="display:flex;justify-content:space-between;align-items:start">
                        <div>
                            <h4>${escapeHtml(w.workoutName)}</h4>
                            <div class="text-muted" style="font-size:0.8rem">Coach: ${escapeHtml(w.trainerName)} · ${formatDate(w.workoutDate)}</div>
                        </div>
                        ${statusBadge(w.status)}
                    </div>
                    <table class="data-table">
                        <thead><tr><th>Exercise</th><th>Sets</th><th>Reps</th><th>Rest</th></tr></thead>
                        <tbody>
                            ${w.exercises.map(ex => `
                                <tr>
                                    <td><strong>${escapeHtml(ex.exerciseName)}</strong></td>
                                    <td>${ex.sets}</td>
                                    <td>${ex.repetitions}</td>
                                    <td>${ex.restSeconds}s</td>
                                </tr>
                            `).join("")}
                        </tbody>
                    </table>
                    ${w.instructions ? `<div class="text-muted" style="font-size:0.82rem">${escapeHtml(w.instructions)}</div>` : ""}
                </div>
            `).join("")
            : `<div class="empty-state">No workout plans assigned yet. Check with your trainer!</div>`;

        container.innerHTML = `
            <div class="kpi-grid">
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Membership Status</div>
                        <div class="kpi-value">${ms ? statusBadge(ms.status) : statusBadge("NONE")}</div>
                        <div class="kpi-sub">${ms ? `${ms.planName} · Expires ${formatDate(ms.endDate)}` : "No active plan"}</div>
                    </div>
                    <div class="kpi-icon kpi-green">💳</div>
                </div>
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Assigned Trainer</div>
                        <div class="kpi-value" style="font-size:1.25rem">${ta ? escapeHtml(ta.trainerName) : "Unassigned"}</div>
                        <div class="kpi-sub">${ta ? escapeHtml(ta.specialization) : "Contact reception"}</div>
                    </div>
                    <div class="kpi-icon kpi-purple">🏋️</div>
                </div>
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Attendance Visits</div>
                        <div class="kpi-value">${portal.thisMonthAttendanceCount}</div>
                        <div class="kpi-sub">${portal.totalAttendanceCount} total check-ins</div>
                    </div>
                    <div class="kpi-icon kpi-blue">🕒</div>
                </div>
                <div class="kpi-card">
                    <div>
                        <div class="kpi-label">Pending Balance</div>
                        <div class="kpi-value ${Number(portal.pendingBalance) > 0 ? "text-warning" : "text-success"}">${formatINR(portal.pendingBalance)}</div>
                        <div class="kpi-sub">Total paid: ${formatINR(portal.totalPaid)}</div>
                    </div>
                    <div class="kpi-icon kpi-amber">₹</div>
                </div>
            </div>

            <div class="grid-even">
                <div class="panel">
                    <div class="panel-header"><h3>My Profile</h3></div>
                    <div class="panel-body">
                        <div class="receipt-row"><span>Full Name</span><strong>${escapeHtml(portal.profile.fullName)}</strong></div>
                        <div class="receipt-row"><span>Email</span><strong>${escapeHtml(portal.profile.email)}</strong></div>
                        <div class="receipt-row"><span>Mobile</span><strong>${escapeHtml(portal.profile.phone)}</strong></div>
                        <div class="receipt-row"><span>Height / Weight</span><strong>${portal.profile.height || "—"} cm / ${portal.profile.weight || "—"} kg</strong></div>
                        <div class="receipt-row"><span>BMI</span><strong>${portal.profile.bmi || "—"}</strong></div>
                        <div class="receipt-row" style="border:none"><span>Joined</span><strong>${formatDate(portal.profile.joiningDate)}</strong></div>
                    </div>
                </div>

                <div class="panel">
                    <div class="panel-header"><h3>Recent Payments</h3></div>
                    <div class="table-wrap">
                        <table class="data-table">
                            <thead><tr><th>Receipt</th><th>Date</th><th>Method</th><th>Amount</th><th>Status</th></tr></thead>
                            <tbody>
                                ${(payHistory.transactions || []).slice(0, 6).map(p => `
                                    <tr>
                                        <td><strong>${escapeHtml(p.receiptNumber)}</strong></td>
                                        <td>${formatDate(p.paymentDate)}</td>
                                        <td>${p.paymentMethod}</td>
                                        <td class="${p.paymentType === 'REFUND' ? 'text-danger' : 'text-success'} fw-bold">${p.paymentType === 'REFUND' ? '-' : ''}${formatINR(p.amount)}</td>
                                        <td>${statusBadge(p.paymentStatus)}</td>
                                    </tr>
                                `).join("") || `<tr><td colspan="5" class="empty-state">No transactions recorded.</td></tr>`}
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <div class="panel">
                <div class="panel-header"><h3>My Assigned Workout Plans</h3></div>
                <div class="panel-body"><div class="workout-grid">${workoutsHtml}</div></div>
            </div>

            <div class="panel">
                <div class="panel-header"><h3>My Attendance History</h3></div>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr><th>Date</th><th>Check-In</th><th>Check-Out</th><th>Duration</th><th>Status</th></tr></thead>
                        <tbody>
                            ${(attHistory || []).slice(0, 10).map(a => `
                                <tr>
                                    <td>${formatDate(a.attendanceDate)}</td>
                                    <td>${formatTime(a.checkInTime)}</td>
                                    <td>${formatTime(a.checkOutTime)}</td>
                                    <td>${a.durationMinutes != null ? a.durationMinutes + " min" : "—"}</td>
                                    <td>${statusBadge(a.status)}</td>
                                </tr>
                            `).join("") || `<tr><td colspan="5" class="empty-state">No attendance records yet.</td></tr>`}
                        </tbody>
                    </table>
                </div>
            </div>
        `;
    } catch (err) {
        container.innerHTML = `<div class="callout warn">Failed to load member portal: ${escapeHtml(err.message)}</div>`;
    }
}
