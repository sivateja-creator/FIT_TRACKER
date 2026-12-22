package com.fittrack.controller;

import com.fittrack.dto.AttendanceDtos;
import com.fittrack.dto.DashboardDtos.*;
import com.fittrack.dto.MemberDtos;
import com.fittrack.dto.MembershipDtos;
import com.fittrack.service.AttendanceService;
import com.fittrack.service.DashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final DashboardService dashboardService;
    private final AttendanceService attendanceService;

    public DashboardController(DashboardService dashboardService, AttendanceService attendanceService) {
        this.dashboardService = dashboardService;
        this.attendanceService = attendanceService;
    }

    @GetMapping("/dashboard/summary")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER')")
    public ResponseEntity<DashboardSummary> getSummary() {
        return ResponseEntity.ok(dashboardService.getDashboardSummary());
    }

    @GetMapping("/dashboard/member-portal/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER','MEMBER')")
    public ResponseEntity<MemberPortalSummary> getMemberPortal(@PathVariable Long memberId) {
        return ResponseEntity.ok(dashboardService.getMemberPortal(memberId));
    }

    @GetMapping("/reports/daily-attendance")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER')")
    public ResponseEntity<List<AttendanceDtos.AttendanceResponse>> dailyAttendanceReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(attendanceService.getDailyAttendance(date));
    }

    @GetMapping("/reports/monthly-attendance")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<MonthlyAttendanceSummary> monthlyAttendanceReport(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(dashboardService.getMonthlyAttendanceReport(year, month));
    }

    @GetMapping("/reports/monthly-revenue")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MonthlyRevenuePoint> monthlyRevenueReport(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(dashboardService.getMonthlyRevenueReport(year, month));
    }

    @GetMapping("/reports/active-members")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<List<MemberDtos.MemberResponse>> activeMembersReport() {
        return ResponseEntity.ok(dashboardService.getActiveMembersReport());
    }

    @GetMapping("/reports/expired-memberships")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<List<MembershipDtos.MembershipResponse>> expiredMembershipsReport() {
        return ResponseEntity.ok(dashboardService.getExpiredMembershipsReport());
    }

    @GetMapping("/reports/trainer-wise-members")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<List<TrainerMemberReportRow>> trainerWiseReport() {
        return ResponseEntity.ok(dashboardService.getTrainerWiseReport());
    }

    @GetMapping("/reports/pending-payments")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<List<MembershipDtos.MembershipResponse>> pendingPaymentsReport() {
        return ResponseEntity.ok(dashboardService.getPendingPaymentsReport());
    }
}
