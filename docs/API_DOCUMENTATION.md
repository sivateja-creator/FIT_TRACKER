# FitTrack – REST API Documentation

**Base URL:** `http://localhost:8080/api`  
**Authentication:** Bearer JWT (`Authorization: Bearer <token>`) obtained via `POST /api/auth/login`.

---

## 1. Health & Authentication

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/health` | Public | API health check |
| `POST` | `/auth/login` | Public | Authenticate user and receive JWT token |
| `POST` | `/auth/register` | Public | Self-register a new `MEMBER` account |
| `GET` | `/auth/me` | Authenticated | Return current signed-in user summary |

```json
// POST /api/auth/login
{
  "email": "admin@powerfit.in",
  "password": "admin123"
}
```

---

## 2. Members (`/api/members`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/members` | `ADMIN`, `RECEPTIONIST` | Register a new gym member (unique email validated) |
| `GET` | `/members?search=&status=` | `ADMIN`, `RECEPTIONIST`, `TRAINER` | List/search members (includes live BMI, plan, trainer) |
| `GET` | `/members/{id}` | All authenticated | Get individual member details |
| `PUT` | `/members/{id}` | `ADMIN`, `RECEPTIONIST` | Update member information |
| `DELETE` | `/members/{id}` | `ADMIN` | Soft deactivate member (`status = INACTIVE`) |
| `PUT` | `/members/{id}/reactivate` | `ADMIN`, `RECEPTIONIST` | Reactivate an inactive member |

---

## 3. Trainers & Assignments (`/api/trainers`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/trainers` | `ADMIN` | Add a new trainer |
| `GET` | `/trainers?status=` | All authenticated | List trainers with active member count |
| `GET` | `/trainers/{id}` | All authenticated | Get trainer details |
| `PUT` | `/trainers/{id}` | `ADMIN` | Update trainer details |
| `DELETE` | `/trainers/{id}` | `ADMIN` | Soft deactivate trainer |
| `POST` | `/trainers/assign` | `ADMIN`, `RECEPTIONIST` | Assign active primary trainer (auto-ends prior active assignment) |
| `GET` | `/trainers/assignments` | `ADMIN`, `RECEPTIONIST`, `TRAINER` | List all active assignments |
| `GET` | `/trainers/{id}/members` | `ADMIN`, `RECEPTIONIST`, `TRAINER` | List members assigned to a trainer |
| `POST` | `/trainers/{id}/reassign-members` | `ADMIN` | Atomically reassign all active members to another active trainer |
| `GET` | `/trainers/member/{memberId}/history` | All authenticated | Member trainer assignment history |

---

## 4. Membership Plans (`/api/membership-plans`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/membership-plans?activeOnly=` | Public | List membership plans |
| `POST` | `/membership-plans` | `ADMIN` | Create plan |
| `PUT` | `/membership-plans/{id}` | `ADMIN` | Update plan price/duration |
| `DELETE` | `/membership-plans/{id}` | `ADMIN` | Retire (deactivate) plan |

---

## 5. Memberships (`/api/memberships`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/memberships` | `ADMIN`, `RECEPTIONIST` | Create subscription with auto-calculated inclusive expiry & optional initial payment |
| `GET` | `/memberships?status=` | `ADMIN`, `RECEPTIONIST`, `TRAINER` | List subscriptions (auto-syncs expired first) |
| `GET` | `/memberships/member/{memberId}` | All authenticated | View full subscription history of a member |
| `POST` | `/memberships/member/{memberId}/renew` | `ADMIN`, `RECEPTIONIST` | Renew membership (creates **new** record, preserving history) |
| `PUT` | `/memberships/{id}/cancel` | `ADMIN` | Cancel subscription |
| `POST` | `/memberships/sync-expiry?asOfDate=&includeToday=` | `ADMIN`, `RECEPTIONIST` | Run expiry sync on demand |

---

## 6. Attendance (`/api/attendance`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/attendance/check-in` | `ADMIN`, `RECEPTIONIST` | Check in active member with valid membership (prevents double check-in) |
| `PUT` | `/attendance/{id}/check-out` | `ADMIN`, `RECEPTIONIST` | Check out (must be `>= checkInTime`) |
| `PUT` | `/attendance/{id}/correct` | `ADMIN`, `RECEPTIONIST` | Correct forgotten check-out with mandatory reason (writes `attendance_audit_logs`) |
| `GET` | `/attendance/daily?date=YYYY-MM-DD` | `ADMIN`, `RECEPTIONIST`, `TRAINER` | Daily attendance list |
| `GET` | `/attendance/monthly?year=YYYY&month=M` | `ADMIN`, `RECEPTIONIST`, `TRAINER` | Monthly attendance list |
| `GET` | `/attendance/member/{memberId}` | All authenticated | Member attendance history |
| `GET` | `/attendance/audit-logs?attendanceId=` | `ADMIN`, `RECEPTIONIST` | Immutable correction audit trail |

---

## 7. Payments (`/api/payments`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/payments` | `ADMIN`, `RECEPTIONIST` | Record full or partial payment; generates `RCP-...` receipt |
| `POST` | `/payments/{id}/refund` | `ADMIN` | Create linked `REFUND` ledger entry & recalculate balance |
| `GET` | `/payments` | `ADMIN`, `RECEPTIONIST` | View all ledger transactions |
| `GET` | `/payments/{id}` | `ADMIN`, `RECEPTIONIST`, `MEMBER` | Get receipt details |
| `GET` | `/payments/member/{id}` | `ADMIN`, `RECEPTIONIST`, `MEMBER` | Complete member payment history + summary totals |

---

## 8. Workout Plans (`/api/workouts`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/workouts` | `ADMIN`, `TRAINER` | Create workout plan with exercises |
| `PUT` | `/workouts/{id}` | `ADMIN`, `TRAINER` | Update workout plan & exercise list |
| `GET` | `/workouts` | `ADMIN`, `TRAINER`, `RECEPTIONIST` | List all workout plans |
| `GET` | `/workouts/member/{id}` | All authenticated | View member's assigned workouts |
| `GET` | `/workouts/trainer/{id}` | `ADMIN`, `TRAINER` | View trainer's created workouts |
| `DELETE` | `/workouts/{id}` | `ADMIN`, `TRAINER` | Delete workout plan |

---

## 9. Dashboard & Reports (`/api/dashboard` & `/api/reports`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/dashboard/summary` | `ADMIN`, `RECEPTIONIST`, `TRAINER` | Dynamic KPI metrics, 6-month revenue trend, plan distribution, recent members |
| `GET` | `/dashboard/member-portal/{memberId}` | All authenticated | Personal member dashboard summary |
| `GET` | `/reports/daily-attendance?date=` | `ADMIN`, `RECEPTIONIST`, `TRAINER` | Daily attendance report |
| `GET` | `/reports/monthly-attendance?year=&month=` | `ADMIN`, `RECEPTIONIST` | Monthly attendance + per-member counts |
| `GET` | `/reports/monthly-revenue?year=&month=` | `ADMIN` | Gross payments, refunds, and net revenue |
| `GET` | `/reports/active-members` | `ADMIN`, `RECEPTIONIST` | Active members report |
| `GET` | `/reports/expired-memberships` | `ADMIN`, `RECEPTIONIST` | Expired memberships report |
| `GET` | `/reports/trainer-wise-members` | `ADMIN`, `RECEPTIONIST` | Trainer-wise assigned member report |
| `GET` | `/reports/pending-payments` | `ADMIN`, `RECEPTIONIST` | Pending/partial balance report |

---

## Standard Error Format

```json
{
  "timestamp": "2026-12-22T11:45:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Check-in rejected: Member Rahul Mehta does not have an active valid membership on 2026-12-22"
}
```
