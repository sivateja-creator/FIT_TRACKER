package com.fittrack.controller;

import com.fittrack.dto.AttendanceDtos.*;
import com.fittrack.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/check-in")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<AttendanceResponse> checkIn(@Valid @RequestBody CheckInRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(attendanceService.checkIn(request));
    }

    @PutMapping("/{id}/check-out")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<AttendanceResponse> checkOut(
            @PathVariable Long id,
            @RequestBody(required = false) CheckOutRequest request) {
        return ResponseEntity.ok(attendanceService.checkOut(id, request));
    }

    @PutMapping("/{id}/correct")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<AttendanceResponse> correctAttendance(
            @PathVariable Long id,
            @Valid @RequestBody CorrectionRequest request) {
        return ResponseEntity.ok(attendanceService.correctAttendance(id, request));
    }

    @GetMapping("/daily")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER')")
    public ResponseEntity<List<AttendanceResponse>> getDaily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(attendanceService.getDailyAttendance(date));
    }

    @GetMapping("/monthly")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER')")
    public ResponseEntity<List<AttendanceResponse>> getMonthly(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(attendanceService.getMonthlyAttendance(year, month));
    }

    @GetMapping("/member/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER','MEMBER')")
    public ResponseEntity<List<AttendanceResponse>> getMemberAttendance(@PathVariable Long memberId) {
        return ResponseEntity.ok(attendanceService.getMemberAttendance(memberId));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<List<AuditLogResponse>> getAuditLogs(
            @RequestParam(required = false) Long attendanceId) {
        return ResponseEntity.ok(attendanceService.getAuditLogs(attendanceId));
    }
}
