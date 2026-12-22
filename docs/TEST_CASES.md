# FitTrack – Test Cases & Verification Matrix

| Test ID | Module | Scenario | Expected Result | Automated Test |
|---|---|---|---|---|
| TC-01 | Members | Create member with valid fields + height/weight | `201 Created`, ID auto-generated, BMI accurately calculated (`22.9` for 175cm/70kg) | `memberCrudAndUniqueEmailValidation` |
| TC-02 | Members | Register member with duplicate email (case-insensitive) | `409 Conflict` with descriptive error message | `memberCrudAndUniqueEmailValidation` |
| TC-03 | Members | Deactivate member (`DELETE /api/members/{id}`) | Soft delete sets `status = INACTIVE`; record remains retrievable | `memberCrudAndUniqueEmailValidation` |
| TC-04 | Memberships | Create 30-day membership starting `2026-12-21` | Expiry auto-calculated with inclusive date policy (`endDate = startDate + 29 days`) | `scenario1And5_autoExpiryAndRenewalPreservesHistory` |
| TC-05 | Memberships (Scenario #1) | Membership expires today / past due date | Auto-marked `EXPIRED` by scheduled job & `/sync-expiry` | `scenario1And5_autoExpiryAndRenewalPreservesHistory` |
| TC-06 | Memberships (Scenario #5) | Renew an existing membership | Creates **new** subscription row; old rows preserved in history | `scenario1And5_autoExpiryAndRenewalPreservesHistory` |
| TC-07 | Attendance (Scenario #2) | Check in without active valid membership | Rejected with `400 Bad Request` | `scenario2And6_attendanceValidationAndCorrectionAuditTrail` |
| TC-08 | Attendance | Check in twice on same date without check-out | Rejected with `409 Conflict` | `scenario2And6_attendanceValidationAndCorrectionAuditTrail` |
| TC-09 | Attendance (Scenario #6) | Receptionist corrects forgotten check-out with reason | Status updated to `CORRECTED`, duration calculated, immutable row inserted in `attendance_audit_logs` | `scenario2And6_attendanceValidationAndCorrectionAuditTrail` |
| TC-10 | Payments (Scenario #3) | Pay ₹1,000 toward a ₹2,500 Quarterly plan | `paymentStatus = PARTIAL`, `balanceAmount = ₹1,500` | `scenario3And7And8_partialPaymentsRefundsAndRevenue` |
| TC-11 | Payments | Pay remaining ₹1,500 | `balanceAmount = ₹0`, `paymentStatus = PAID`, unique `RCP-...` receipt generated | `scenario3And7And8_partialPaymentsRefundsAndRevenue` |
| TC-12 | Payments | Issue ₹500 partial refund | Linked `REFUND` ledger entry created (no deletion), balance updated to ₹500 | `scenario3And7And8_partialPaymentsRefundsAndRevenue` |
| TC-13 | Payments (Scenario #7) | Calculate monthly revenue | Computed dynamically as `SUM(COMPLETED PAYMENTS) - SUM(REFUNDS)` | `scenario3And7And8_partialPaymentsRefundsAndRevenue` |
| TC-14 | Payments (Scenario #8) | Request member complete payment history | Returns all payments & refunds with `totalPaid`, `totalRefunded`, `netPaid`, `pendingBalance` | `scenario3And7And8_partialPaymentsRefundsAndRevenue` |
| TC-15 | Trainers (Scenario #4) | Deactivate trainer and reassign all active members | Old assignments marked `ENDED`, new `ACTIVE` assignments created atomically | `scenario4_trainerReassignmentAndWorkouts` |
| TC-16 | Workouts | Create workout plan with multiple exercises | Persisted with `sets`, `repetitions`, `restSeconds` and visible in member portal | `scenario4_trainerReassignmentAndWorkouts` |
| TC-17 | Security / RBAC | Unauthenticated request to `/api/members` | `401 Unauthorized` JSON error | Configured in `SecurityConfig` |
| TC-18 | Security / RBAC | `MEMBER` tries to access `/api/reports/monthly-revenue` | `403 Forbidden` JSON error | `@PreAuthorize("hasRole('ADMIN')")` |
| TC-19 | Frontend | Landing page loads live plans from API | Renders 5 PowerFit plans dynamically | Verified manually |
| TC-20 | Frontend | Print receipt & export report CSV | Opens print-optimized receipt / downloads valid `.csv` | Verified manually |
