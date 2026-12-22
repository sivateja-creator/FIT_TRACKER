package com.fittrack.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class DashboardDtos {

    public record DashboardSummary(
            long totalMembers,
            long activeMembers,
            long expiredMembers,
            long totalTrainers,
            long todayAttendance,
            BigDecimal monthlyRevenue,
            BigDecimal previousMonthRevenue,
            BigDecimal pendingPayments,
            long expiringSoonCount,
            List<MemberDtos.MemberResponse> recentMembers,
            List<MonthlyRevenuePoint> revenueTrend,
            Map<String, Long> planDistribution
    ) {}

    public record MonthlyRevenuePoint(
            String label,
            int year,
            int month,
            BigDecimal grossPayments,
            BigDecimal refunds,
            BigDecimal netRevenue
    ) {}

    public record TrainerMemberReportRow(
            Long trainerId,
            String trainerName,
            String specialization,
            String status,
            long assignedCount,
            List<String> memberNames
    ) {}

    public record MonthlyAttendanceSummary(
            int year,
            int month,
            long totalVisits,
            long uniqueMembers,
            List<AttendanceDtos.AttendanceResponse> records,
            List<MemberAttendanceCount> perMemberCounts
    ) {}

    public record MemberAttendanceCount(
            Long memberId,
            String memberName,
            long visitCount
    ) {}

    public record MemberPortalSummary(
            MemberDtos.MemberResponse profile,
            MembershipDtos.MembershipResponse currentMembership,
            TrainerDtos.AssignmentResponse trainerAssignment,
            long totalAttendanceCount,
            long thisMonthAttendanceCount,
            BigDecimal totalPaid,
            BigDecimal pendingBalance,
            List<WorkoutDtos.WorkoutPlanResponse> workouts,
            LocalDate today
    ) {}
}
