# FitTrack – Gym Management & Fitness Center Management System

A complete **Java Full Stack** real-world web application for **PowerFit Fitness Center**, built with **Spring Boot**, **Hibernate**, **Spring Data JPA**, **MySQL 8**, **Spring Security (JWT)**, and **HTML5 / CSS3 / JavaScript**.

---

## Project Structure

```
d:\FIT\
├── backend/                  # Spring Boot 3.5 REST API (Maven)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/fittrack/
│       │   ├── config/       # SecurityConfig (JWT/CORS/RBAC) & DataSeeder
│       │   ├── controller/   # 9 REST controllers
│       │   ├── dto/          # Validated Java record DTOs
│       │   ├── entity/       # 11 JPA entities + enums
│       │   ├── exception/    # GlobalExceptionHandler & custom exceptions
│       │   ├── repository/   # 10 Spring Data JPA repositories
│       │   ├── security/     # JwtUtil, JwtAuthFilter, UserDetailsService
│       │   └── service/      # 8 transactional business service classes
│       ├── main/resources/
│       │   ├── application.properties       # MySQL 8 default config
│       │   └── application-demo.properties  # Zero-setup H2 (MySQL mode) profile
│       └── test/java/com/fittrack/
│           └── FitTrackApplicationTests.java
├── frontend/                 # Responsive HTML5 + CSS3 + JS (10 pages)
│   ├── index.html            # Public landing page with live plans
│   ├── login.html            # Login + Member self-registration + quick role demos
│   ├── dashboard.html        # Admin/Staff KPIs & Member Personal Portal
│   ├── members.html          # Member CRUD, BMI & soft deactivation
│   ├── trainers.html         # Trainer CRUD, assignments & bulk reassignment
│   ├── memberships.html      # Subscriptions, auto-expiry, renewals & plan CRUD
│   ├── attendance.html       # Check-in/out, validation & audited corrections
│   ├── payments.html         # Partial payments, refunds & printable receipts
│   ├── workouts.html         # Multi-exercise workout builder & member viewer
│   ├── reports.html          # 7 dynamic reports with CSV export & Print
│   ├── css/                  # style.css, dashboard.css
│   └── js/                   # api.js, layout.js, page modules
├── database/
│   ├── schema.sql            # Complete MySQL 8 DDL (11 tables, indexes, FKs)
│   └── seed.sql              # SQL seed script for plans, trainers & sample members
└── docs/
    ├── ER_DIAGRAM.md         # Mermaid ER diagram & relationships
    ├── API_DOCUMENTATION.md  # Full REST API specification
    ├── TEST_CASES.md         # Test matrix for CRUD & all 8 real-world scenarios
    └── PROJECT_REPORT.md     # Complete project report
```

---

## Quick Start

### Option A: Run with MySQL 8 (Production Mode)
1. Optionally execute `database/schema.sql` in MySQL Workbench (Hibernate also auto-creates/updates tables via `createDatabaseIfNotExist=true` and `ddl-auto=update`).
2. Update credentials in `backend/src/main/resources/application.properties` or set env vars:
   - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
3. Start the backend:
   ```powershell
   mvn -f backend/pom.xml spring-boot:run
   ```

### Option B: Run Instantly with Zero Setup (`demo` H2 MySQL-mode Profile)
```powershell
mvn -f backend/pom.xml spring-boot:run "-Dspring-boot.run.profiles=demo"
```
This automatically starts on `http://localhost:8080`, creates all 11 tables, and seeds realistic PowerFit data (5 plans, 8 trainers, 16 members, subscriptions, partial payments, expired records, renewed history, attendance, and workouts).

### Open the Frontend
Open `frontend/index.html` (or serve the `frontend/` folder with VS Code Live Server or `npx serve frontend` / `python -m http.server 5500 -d frontend`) and navigate to `http://localhost:5500/index.html`.

---

## Seeded Demo Login Credentials

| Role | Email | Password |
|---|---|---|
| **Admin / Gym Owner** | `admin@powerfit.in` | `admin123` |
| **Receptionist** | `reception@powerfit.in` | `reception123` |
| **Trainer (Arjun Nair)** | `arjun@powerfit.in` | `trainer123` |
| **Member (Rahul Mehta)** | `rahul@powerfit.in` | `member123` |

*(You can click any role card directly on `login.html` to auto-fill credentials.)*

---

## Running Automated Tests

```powershell
mvn -f backend/pom.xml test
```
Tests run against an isolated H2 in-memory database (MySQL compatibility mode) and validate Member CRUD, unique email enforcement, soft deactivation, auto-expiry, renewal history preservation, attendance checks, correction audit trail, partial payments, refunds, monthly revenue, trainer reassignment, and workout plans.
