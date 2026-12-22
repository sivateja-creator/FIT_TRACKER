/* =====================================================================
   FitTrack API Client, Auth Helpers, Formatting & Toast Utility
   ===================================================================== */

// For deployment: replace null with your live backend URL (e.g. "https://fittrack-api.onrender.com/api")
const DEPLOYED_API_URL = null;
const isLocalHost = ["localhost", "127.0.0.1", ""].includes(window.location.hostname);
const API_BASE = window.FITTRACK_API_BASE
    || DEPLOYED_API_URL
    || (isLocalHost ? "http://localhost:8080/api" : `${window.location.origin}/api`);

const FitTrackAuth = {
    getToken() { return localStorage.getItem("fittrack_token"); },
    getUser() {
        try { return JSON.parse(localStorage.getItem("fittrack_user") || "null"); }
        catch { return null; }
    },
    saveSession(authResponse) {
        localStorage.setItem("fittrack_token", authResponse.token);
        localStorage.setItem("fittrack_user", JSON.stringify({
            userId: authResponse.userId,
            fullName: authResponse.fullName,
            email: authResponse.email,
            role: authResponse.role,
            memberId: authResponse.memberId,
            trainerId: authResponse.trainerId
        }));
    },
    clearSession() {
        localStorage.removeItem("fittrack_token");
        localStorage.removeItem("fittrack_user");
    },
    requireAuth(allowedRoles) {
        const token = this.getToken();
        const user = this.getUser();
        if (!token || !user) {
            window.location.href = "login.html";
            return null;
        }
        if (allowedRoles && !allowedRoles.includes(user.role)) {
            showToast("You do not have access to this page.", "error");
            window.location.href = "dashboard.html";
            return null;
        }
        return user;
    },
    logout() {
        this.clearSession();
        window.location.href = "login.html";
    }
};

async function apiFetch(endpoint, options = {}) {
    const token = FitTrackAuth.getToken();
    const headers = {
        "Content-Type": "application/json",
        ...(options.headers || {})
    };
    if (token) {
        headers["Authorization"] = `Bearer ${token}`;
    }

    const res = await fetch(`${API_BASE}${endpoint}`, {
        ...options,
        headers
    });

    if (res.status === 401 && !endpoint.startsWith("/auth/login")) {
        FitTrackAuth.clearSession();
        window.location.href = "login.html";
        throw new Error("Session expired. Please sign in again.");
    }

    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = text; }

    if (!res.ok) {
        const message = (data && data.message) || `Request failed (${res.status})`;
        throw new Error(message);
    }
    return data;
}

function formatINR(value) {
    const num = Number(value || 0);
    return "₹" + num.toLocaleString("en-IN", { maximumFractionDigits: 2 });
}

function formatDate(iso) {
    if (!iso) return "—";
    const parts = String(iso).split("T")[0].split("-");
    if (parts.length !== 3) return iso;
    return `${parts[2]}-${parts[1]}-${parts[0]}`;
}

function formatTime(timeStr) {
    if (!timeStr) return "—";
    const [hStr, mStr] = String(timeStr).split(":");
    let h = parseInt(hStr, 10);
    const suffix = h >= 12 ? "PM" : "AM";
    h = h % 12 || 12;
    return `${String(h).padStart(2, "0")}:${mStr} ${suffix}`;
}

function todayISO() {
    const now = new Date();
    const y = now.getFullYear();
    const m = String(now.getMonth() + 1).padStart(2, "0");
    const d = String(now.getDate()).padStart(2, "0");
    return `${y}-${m}-${d}`;
}

function statusBadge(status) {
    const s = String(status || "").toUpperCase();
    const map = {
        ACTIVE: "badge-success",
        PAID: "badge-success",
        COMPLETED: "badge-success",
        CHECKED_OUT: "badge-success",
        PARTIAL: "badge-warning",
        PENDING: "badge-warning",
        CHECKED_IN: "badge-info",
        CORRECTED: "badge-purple",
        EXPIRED: "badge-danger",
        INACTIVE: "badge-muted",
        CANCELLED: "badge-danger",
        REFUNDED: "badge-danger",
        REFUND: "badge-danger",
        PAYMENT: "badge-success",
        ENDED: "badge-muted",
        NONE: "badge-muted"
    };
    return `<span class="badge ${map[s] || "badge-muted"}">${s.replaceAll("_", " ")}</span>`;
}

function escapeHtml(str) {
    return String(str ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
}

function showToast(message, type = "success") {
    let container = document.getElementById("toast-container");
    if (!container) {
        container = document.createElement("div");
        container.id = "toast-container";
        container.className = "toast-container";
        document.body.appendChild(container);
    }
    const toast = document.createElement("div");
    toast.className = `toast ${type}`;
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => {
        toast.style.opacity = "0";
        toast.style.transition = "opacity 0.25s ease";
        setTimeout(() => toast.remove(), 260);
    }, 3600);
}

function openModal(id) {
    const el = document.getElementById(id);
    if (el) el.classList.add("open");
}

function closeModal(id) {
    const el = document.getElementById(id);
    if (el) el.classList.remove("open");
}

function downloadCSV(filename, headers, rows) {
    const csv = [
        headers.map(h => `"${String(h).replace(/"/g, '""')}"`).join(","),
        ...rows.map(r => r.map(v => `"${String(v ?? "").replace(/"/g, '""')}"`).join(","))
    ].join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
}
