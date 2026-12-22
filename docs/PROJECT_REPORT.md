# Project Report: FitTrack – PowerFit Fitness Center Management System

## 1. Executive Summary
**FitTrack** is a full-stack web application engineered for **PowerFit Fitness Center** to replace paper registers and spreadsheets with a centralized, role-based digital platform. Built on **Spring Boot 3.5**, **Spring Data JPA / Hibernate**, **MySQL 8**, **Spring Security (JWT)**, and a responsive **HTML5 / CSS3 / JavaScript** frontend, FitTrack automates member lifecycle management, membership expiry tracking, trainer assignments, attendance validation with audit trails, partial payment ledgers, workout scheduling, and executive reporting.

## 2. Problem Statement
PowerFit Fitness Center manages hundreds of members, 8 trainers, 5 membership plans, and ~100 daily check-ins. Manual operations caused:
- Error-prone member tracking and difficulty spotting expiring subscriptions.
- Lost, duplicated, or un-reconciled payment records and missing partial balances.
- Unclear trainer-to-member allocations when coaches change or leave.
- No validation against expired members checking in and no audit trail for edited attendance.
- Slow, manual monthly revenue calculations.

## 3. Architecture & Technology Stack
- **Presentation Layer:** HTML5, CSS3 (custom design system + responsive + print CSS), Vanilla JavaScript (`fetch` API, role-aware navigation, SVG/CSS charts, CSV export).
- **API / Controller Layer:** Spring Boot REST controllers returning structured JSON and appropriate HTTP status codes (`200`, `201`, `400`, `401`, `403`, `404`, `409`).
- **Service Layer:** Transactional business logic, validation rules, expiry calculation, financial ledger reconciliation, and audit logging.
- **Persistence Layer:** Spring Data JPA repositories backed by Hibernate 6 ORM.
- **Database:** MySQL 8.x (`fittrack_db`) with 11 normalized relational tables (plus an optional embedded H2 MySQL-mode `demo` profile for zero-setup evaluation).
- **Security:** Stateless JWT authentication (JJWT 0.12.7), BCrypt password hashing, and method-level RBAC across `ADMIN`, `RECEPTIONIST`, `TRAINER`, and `MEMBER`.

## 4. Key Functional Modules Implemented
1. **Admin / Staff Dashboard & Member Portal** — Real-time KPI cards, 6-month net revenue bar chart, active plan distribution, expiring-soon alert banner, recent members, and dedicated member self-service portal.
2. **Member Management (CRUD)** — Searchable directory, full profile & emergency contact fields, live BMI calculation, unique email enforcement, and soft deactivation preserving historical data.
3. **Membership Plans & Subscriptions** — Manage 5+ plans, automatic inclusive expiry calculation, scheduled & on-demand expiry sync, and history-preserving renewals.
4. **Trainer Management & Assignment** — Trainer CRUD with specializations and salaries, single active primary trainer enforcement, and atomic roster reassignment when a trainer leaves.
5. **Attendance Management & Audit Trail** — Active-membership check-in gate, double-check-in prevention, check-out validation, and receptionist correction modal logging permanently to `attendance_audit_logs`.
6. **Payment Management & Receipts** — Partial payment support with live balance calculation, immutable `REFUND` ledger entries (never casually deleting transactions), printable `RCP-...` receipts, and full member transaction history.
7. **Workout Plan Management** — Multi-exercise plan builder (`sets`, `repetitions`, `restSeconds`, coach instructions) visible directly inside the Member portal.
8. **Reports & Analytics** — 7 dynamic reports (Daily Attendance, Monthly Attendance, Monthly Revenue, Active Members, Expired Memberships, Trainer-Wise Roster, Pending Payments) with CSV export and print formatting.

## 5. Handling Real-World Scenarios
All 8 challenge scenarios from the specification are implemented in production code and covered by automated Spring Boot tests in `backend/src/test/java/com/fittrack/FitTrackApplicationTests.java`.

## 6. Future Enhancements
- Email/SMS automated reminders 7 days before expiry.
- QR code member ID card scanning for instant check-in.
- Online payment gateway integration (Razorpay/UPI webhook verification).
- OpenAPI / Swagger UI interactive docs and Docker Compose deployment.
