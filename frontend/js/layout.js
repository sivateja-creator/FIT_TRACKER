/* =====================================================================
   FitTrack Shared App Layout (Sidebar Navigation + Topbar + Role Guards)
   ===================================================================== */

const NAV_ITEMS = [
    { href: "dashboard.html", icon: "📊", label: "Dashboard", roles: ["ADMIN", "RECEPTIONIST", "TRAINER", "MEMBER"] },
    { href: "members.html", icon: "👥", label: "Members", roles: ["ADMIN", "RECEPTIONIST", "TRAINER"] },
    { href: "trainers.html", icon: "🏋️", label: "Trainers & Assign", roles: ["ADMIN", "RECEPTIONIST", "TRAINER"] },
    { href: "memberships.html", icon: "💳", label: "Memberships & Plans", roles: ["ADMIN", "RECEPTIONIST", "TRAINER"] },
    { href: "attendance.html", icon: "🕒", label: "Attendance", roles: ["ADMIN", "RECEPTIONIST", "TRAINER"] },
    { href: "payments.html", icon: "₹", label: "Payments", roles: ["ADMIN", "RECEPTIONIST"] },
    { href: "workouts.html", icon: "🔥", label: "Workout Plans", roles: ["ADMIN", "TRAINER", "RECEPTIONIST", "MEMBER"] },
    { href: "reports.html", icon: "📈", label: "Reports & Analytics", roles: ["ADMIN", "RECEPTIONIST"] }
];

function renderAppLayout(activePage, title, subtitle, allowedRoles) {
    const user = FitTrackAuth.requireAuth(allowedRoles);
    if (!user) return null;

    const sidebarEl = document.getElementById("sidebar");
    if (sidebarEl) {
        const navHtml = NAV_ITEMS
            .filter(item => item.roles.includes(user.role))
            .map(item => `
                <a href="${item.href}" class="nav-item ${item.href === activePage ? "active" : ""}">
                    <span class="nav-icon">${item.icon}</span>
                    <span>${item.label}</span>
                </a>
            `).join("");

        const initials = (user.fullName || "U")
            .split(" ")
            .map(p => p[0])
            .slice(0, 2)
            .join("")
            .toUpperCase();

        sidebarEl.innerHTML = `
            <div class="sidebar-header">
                <a href="dashboard.html" class="brand" style="color:#fff">
                    <span class="brand-mark">FT</span>
                    <div>
                        <div>FitTrack</div>
                        <div class="sidebar-subtitle">PowerFit Center</div>
                    </div>
                </a>
            </div>
            <nav class="sidebar-nav">${navHtml}</nav>
            <div class="sidebar-footer">
                <div class="user-chip">
                    <span class="user-avatar">${initials}</span>
                    <div class="user-meta">
                        <strong title="${escapeHtml(user.fullName)}">${escapeHtml(user.fullName)}</strong>
                        <span>${user.role}</span>
                    </div>
                </div>
                <button class="btn btn-outline btn-sm btn-block" onclick="FitTrackAuth.logout()"
                        style="background:rgba(255,255,255,0.06);color:#e2e8f0;border-color:rgba(255,255,255,0.14)">
                    Sign Out
                </button>
            </div>
        `;
    }

    const titleEl = document.getElementById("page-title");
    const subEl = document.getElementById("page-subtitle");
    if (titleEl) titleEl.textContent = title;
    if (subEl) subEl.textContent = subtitle || "";

    const menuBtn = document.getElementById("mobile-menu-btn");
    if (menuBtn && sidebarEl) {
        menuBtn.addEventListener("click", () => sidebarEl.classList.toggle("open"));
    }

    return user;
}
