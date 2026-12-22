# FitTrack – Entity Relationship Diagram (MySQL)

```mermaid
erDiagram
    MEMBERS {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR phone
        VARCHAR gender
        DATE date_of_birth
        VARCHAR address
        DATE joining_date
        DOUBLE height
        DOUBLE weight
        VARCHAR emergency_contact
        VARCHAR status
        DATETIME created_at
        DATETIME updated_at
    }

    TRAINERS {
        BIGINT id PK
        VARCHAR name
        VARCHAR email UK
        VARCHAR phone
        VARCHAR specialization
        INT experience_years
        DECIMAL salary
        DATE joining_date
        VARCHAR availability
        VARCHAR status
        DATETIME created_at
        DATETIME updated_at
    }

    USERS {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR role
        BIGINT member_id FK
        BIGINT trainer_id FK
        BOOLEAN active
        DATETIME created_at
    }

    MEMBERSHIP_PLANS {
        BIGINT id PK
        VARCHAR name UK
        INT duration_days
        DECIMAL price
        VARCHAR description
        BOOLEAN active
        DATETIME created_at
        DATETIME updated_at
    }

    MEMBERSHIPS {
        BIGINT id PK
        BIGINT member_id FK
        BIGINT plan_id FK
        DATE start_date
        DATE end_date
        DECIMAL plan_price
        DECIMAL paid_amount
        DECIMAL balance_amount
        VARCHAR status
        VARCHAR payment_status
        VARCHAR notes
        DATETIME created_at
        DATETIME updated_at
    }

    TRAINER_ASSIGNMENTS {
        BIGINT id PK
        BIGINT member_id FK
        BIGINT trainer_id FK
        DATE start_date
        DATE end_date
        VARCHAR status
        VARCHAR notes
        DATETIME created_at
    }

    ATTENDANCE {
        BIGINT id PK
        BIGINT member_id FK
        DATE attendance_date
        TIME check_in_time
        TIME check_out_time
        VARCHAR status
        VARCHAR corrected_by
        VARCHAR correction_reason
        DATETIME corrected_at
        DATETIME created_at
    }

    ATTENDANCE_AUDIT_LOGS {
        BIGINT id PK
        BIGINT attendance_id FK
        TIME previous_check_out
        TIME new_check_out
        VARCHAR corrected_by
        VARCHAR reason
        DATETIME corrected_at
    }

    PAYMENTS {
        BIGINT id PK
        BIGINT member_id FK
        BIGINT membership_id FK
        DECIMAL amount
        DATE payment_date
        VARCHAR payment_method
        VARCHAR transaction_reference
        VARCHAR payment_status
        VARCHAR payment_type
        BIGINT related_payment_id FK
        VARCHAR receipt_number UK
        VARCHAR notes
        VARCHAR recorded_by
        DATETIME created_at
    }

    WORKOUT_PLANS {
        BIGINT id PK
        BIGINT member_id FK
        BIGINT trainer_id FK
        VARCHAR workout_name
        DATE workout_date
        TEXT instructions
        VARCHAR status
        DATETIME created_at
        DATETIME updated_at
    }

    WORKOUT_EXERCISES {
        BIGINT id PK
        BIGINT workout_plan_id FK
        VARCHAR exercise_name
        INT sets
        INT repetitions
        INT rest_seconds
        VARCHAR notes
    }

    MEMBERS ||--o{ MEMBERSHIPS : "subscribes to"
    MEMBERSHIP_PLANS ||--o{ MEMBERSHIPS : "purchased as"
    MEMBERS ||--o{ PAYMENTS : "makes"
    MEMBERSHIPS ||--o{ PAYMENTS : "paid by"
    PAYMENTS ||--o{ PAYMENTS : "refunded via"
    MEMBERS ||--o{ ATTENDANCE : "checks in"
    ATTENDANCE ||--o{ ATTENDANCE_AUDIT_LOGS : "audited by"
    MEMBERS ||--o{ TRAINER_ASSIGNMENTS : "assigned"
    TRAINERS ||--o{ TRAINER_ASSIGNMENTS : "coaches"
    MEMBERS ||--o{ WORKOUT_PLANS : "receives"
    TRAINERS ||--o{ WORKOUT_PLANS : "creates"
    WORKOUT_PLANS ||--|{ WORKOUT_EXERCISES : "contains"
    MEMBERS ||--o| USERS : "logs in via"
    TRAINERS ||--o| USERS : "logs in via"
```

## Key Relationship Summary

- **1 : N** — One `member` can hold multiple historical `memberships` (renewals create new rows without overwriting history).
- **1 : N** — One `membership_plan` can be subscribed to by many `memberships` (price is snapshotted on each subscription).
- **1 : N** — One `member` can make multiple `payments`, including partial installments and refund entries.
- **1 : N** — One `payment` can link to `REFUND` ledger entries via `related_payment_id` (no financial deletion).
- **1 : N** — One `member` generates daily `attendance` rows; any receptionist correction appends an immutable row to `attendance_audit_logs`.
- **M : N (mapped via `trainer_assignments`)** — One `trainer` coaches multiple `members`; each `member` has at most one `ACTIVE` primary trainer at a time.
- **1 : N** — One `workout_plan` contains multiple `workout_exercises` (cascaded on delete).
