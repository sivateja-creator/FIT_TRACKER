package com.fittrack.dto;

import com.fittrack.entity.AttendanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class AttendanceDtos {

    public record CheckInRequest(
            @NotNull(message = "Member ID is required")
            Long memberId,
            LocalDate date,
            LocalTime checkInTime
    ) {}

    public record CheckOutRequest(
            LocalTime checkOutTime
    ) {}

    public record CorrectionRequest(
            @NotNull(message = "Corrected check-out time is required")
            LocalTime checkOutTime,

            @NotBlank(message = "Correction reason is required for audit trail")
            String reason
    ) {}

    public record AttendanceResponse(
            Long id,
            Long memberId,
            String memberName,
            LocalDate attendanceDate,
            LocalTime checkInTime,
            LocalTime checkOutTime,
            Long durationMinutes,
            AttendanceStatus status,
            String correctedBy,
            String correctionReason,
            LocalDateTime correctedAt
    ) {}

    public record AuditLogResponse(
            Long id,
            Long attendanceId,
            String memberName,
            LocalDate attendanceDate,
            LocalTime previousCheckOut,
            LocalTime newCheckOut,
            String correctedBy,
            String reason,
            LocalDateTime correctedAt
    ) {}
}
