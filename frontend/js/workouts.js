const user = renderAppLayout("workouts.html", "Workout Plans", "Create and view structured training schedules", ["ADMIN", "TRAINER", "RECEPTIONIST", "MEMBER"]);
const canEdit = user && (user.role === "ADMIN" || user.role === "TRAINER");
let workoutsCache = [];
let membersCache = [];
let trainersCache = [];

if (user) {
    if (canEdit) {
        document.getElementById("topbar-actions").innerHTML = `<button class="btn btn-primary btn-sm" onclick="openCreateWorkout()">+ Create Workout</button>`;
    }
    loadWorkoutsPage();
}

async function loadWorkoutsPage() {
    try {
        if (user.role === "MEMBER" && user.memberId) {
            workoutsCache = await apiFetch(`/workouts/member/${user.memberId}`);
        } else {
            const [wp, members, trainers] = await Promise.all([
                user.role === "TRAINER" && user.trainerId ? apiFetch(`/workouts/trainer/${user.trainerId}`) : apiFetch("/workouts"),
                apiFetch("/members"),
                apiFetch("/trainers")
            ]);
            workoutsCache = wp;
            membersCache = members;
            trainersCache = trainers;
        }
        renderWorkouts();
    } catch (err) {
        showToast(err.message, "error");
    }
}

function renderWorkouts() {
    const grid = document.getElementById("workout-grid");
    if (!workoutsCache.length) {
        grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1">No workout plans found yet.</div>`;
        return;
    }
    grid.innerHTML = workoutsCache.map(w => `
        <div class="workout-card">
            <div style="display:flex;justify-content:space-between;align-items:start;gap:10px">
                <div>
                    <h3 style="font-size:1.05rem">${escapeHtml(w.workoutName)}</h3>
                    <div class="text-muted" style="font-size:0.8rem">Member: <strong>${escapeHtml(w.memberName)}</strong> · Coach: ${escapeHtml(w.trainerName)}</div>
                    <div class="text-muted" style="font-size:0.76rem">Date: ${formatDate(w.workoutDate)}</div>
                </div>
                ${statusBadge(w.status)}
            </div>
            <table class="data-table">
                <thead><tr><th>Exercise</th><th>Sets</th><th>Reps</th><th>Rest</th></tr></thead>
                <tbody>
                    ${w.exercises.map(ex => `
                        <tr>
                            <td><strong>${escapeHtml(ex.exerciseName)}</strong>${ex.notes ? `<div class="text-muted" style="font-size:0.72rem">${escapeHtml(ex.notes)}</div>` : ""}</td>
                            <td>${ex.sets}</td>
                            <td>${ex.repetitions}</td>
                            <td>${ex.restSeconds}s</td>
                        </tr>
                    `).join("")}
                </tbody>
            </table>
            ${w.instructions ? `<div class="callout green" style="margin:0;font-size:0.8rem">${escapeHtml(w.instructions)}</div>` : ""}
            ${canEdit ? `
                <div class="action-group" style="justify-content:flex-end">
                    <button class="btn btn-outline btn-sm" onclick="openEditWorkout(${w.id})">Edit</button>
                    <button class="btn btn-soft-danger btn-sm" onclick="deleteWorkout(${w.id})">Delete</button>
                </div>` : ""}
        </div>
    `).join("");
}

function populateSelects() {
    document.getElementById("wp-member").innerHTML = membersCache
        .map(m => `<option value="${m.id}">#${m.id} ${escapeHtml(m.fullName)}</option>`).join("");
    document.getElementById("wp-trainer").innerHTML = trainersCache
        .filter(t => t.status === "ACTIVE")
        .map(t => `<option value="${t.id}">${escapeHtml(t.name)} (${escapeHtml(t.specialization)})</option>`).join("");
}

function addExerciseRow(ex = {}) {
    const container = document.getElementById("exercise-rows");
    const row = document.createElement("div");
    row.className = "exercise-row-form";
    row.innerHTML = `
        <div class="form-group" style="margin:0">
            <label>Exercise</label>
            <input class="form-control ex-name" value="${escapeHtml(ex.exerciseName || "")}" placeholder="Bench Press" required>
        </div>
        <div class="form-group" style="margin:0">
            <label>Sets</label>
            <input type="number" min="1" class="form-control ex-sets" value="${ex.sets || 3}" required>
        </div>
        <div class="form-group" style="margin:0">
            <label>Reps</label>
            <input type="number" min="1" class="form-control ex-reps" value="${ex.repetitions || 12}" required>
        </div>
        <div class="form-group" style="margin:0">
            <label>Rest (s)</label>
            <input type="number" min="0" class="form-control ex-rest" value="${ex.restSeconds ?? 60}">
        </div>
        <button type="button" class="btn btn-soft-danger btn-sm" onclick="this.parentElement.remove()">×</button>
    `;
    container.appendChild(row);
}

function openCreateWorkout() {
    populateSelects();
    document.getElementById("wp-modal-title").textContent = "Create Workout Plan";
    document.getElementById("workout-form").reset();
    document.getElementById("wp-id").value = "";
    document.getElementById("wp-date").value = todayISO();
    if (user.trainerId) document.getElementById("wp-trainer").value = user.trainerId;
    document.getElementById("exercise-rows").innerHTML = "";
    addExerciseRow({ exerciseName: "Bench Press", sets: 3, repetitions: 12, restSeconds: 90 });
    addExerciseRow({ exerciseName: "Squats", sets: 3, repetitions: 15, restSeconds: 120 });
    openModal("workout-modal");
}

function openEditWorkout(id) {
    const w = workoutsCache.find(x => x.id === id);
    if (!w) return;
    populateSelects();
    document.getElementById("wp-modal-title").textContent = `Edit Workout – ${w.workoutName}`;
    document.getElementById("wp-id").value = w.id;
    document.getElementById("wp-name").value = w.workoutName;
    document.getElementById("wp-date").value = w.workoutDate;
    document.getElementById("wp-member").value = w.memberId;
    document.getElementById("wp-trainer").value = w.trainerId;
    document.getElementById("wp-instructions").value = w.instructions || "";
    const container = document.getElementById("exercise-rows");
    container.innerHTML = "";
    w.exercises.forEach(ex => addExerciseRow(ex));
    openModal("workout-modal");
}

document.getElementById("workout-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = document.getElementById("wp-id").value;
    const exercises = [...document.querySelectorAll("#exercise-rows .exercise-row-form")].map(row => ({
        exerciseName: row.querySelector(".ex-name").value.trim(),
        sets: Number(row.querySelector(".ex-sets").value),
        repetitions: Number(row.querySelector(".ex-reps").value),
        restSeconds: Number(row.querySelector(".ex-rest").value || 60),
        notes: null
    }));
    if (!exercises.length) {
        showToast("Add at least one exercise", "error");
        return;
    }
    const payload = {
        memberId: Number(document.getElementById("wp-member").value),
        trainerId: Number(document.getElementById("wp-trainer").value),
        workoutName: document.getElementById("wp-name").value.trim(),
        workoutDate: document.getElementById("wp-date").value,
        instructions: document.getElementById("wp-instructions").value.trim() || null,
        status: "ACTIVE",
        exercises
    };
    try {
        if (id) {
            await apiFetch(`/workouts/${id}`, { method: "PUT", body: JSON.stringify(payload) });
            showToast("Workout updated");
        } else {
            await apiFetch("/workouts", { method: "POST", body: JSON.stringify(payload) });
            showToast("Workout plan created");
        }
        closeModal("workout-modal");
        loadWorkoutsPage();
    } catch (err) {
        showToast(err.message, "error");
    }
});

async function deleteWorkout(id) {
    if (!confirm("Delete this workout plan?")) return;
    try {
        await apiFetch(`/workouts/${id}`, { method: "DELETE" });
        showToast("Workout deleted");
        loadWorkoutsPage();
    } catch (err) {
        showToast(err.message, "error");
    }
}
