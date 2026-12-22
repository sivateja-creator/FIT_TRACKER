package com.fittrack.service;

import com.fittrack.dto.AttendanceDtos;
import com.fittrack.dto.DashboardDtos.*;
import com.fittrack.dto.MemberDtos;
import com.fittrack.dto.MembershipDtos;
import com.fittrack.dto.TrainerDtos;
import com.fittrack.entity.*;
import com.fittrack.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final MemberRepository memberRepo;
    private final TrainerRepository trainerRepo;
    private final MembershipRepository membershipRepo;
    private final TrainerAssignmentRepository assignmentRepo;
    private final AttendanceRepository attendanceRepo;
    private final PaymentRepository paymentRepo;
    private final MembershipService membershipService;
    private final MemberService memberService;
    private final TrainerService trainerService;
    private final AttendanceService attendanceService;
    private final WorkoutService workoutService;

    public DashboardService(
            MemberRepository memberRepo,
            TrainerRepository trainerRepo,
            MembershipRepository membershipRepo,
            TrainerAssignmentRepository assignmentRepo,
            AttendanceRepository attendanceRepo,
            PaymentRepository paymentRepo,
            MembershipService membershipService,
            MemberService memberService,
            TrainerService trainerService,
            AttendanceService attendanceService,
            WorkoutService workoutService) {
        this.memberRepo = memberRepo;
        this.trainerRepo = trainerRepo;
        this.membershipRepo = membershipRepo;
        this.assignmentRepo = assignmentRepo;
        this.attendanceRepo = attendanceRepo;
        this.paymentRepo = paymentRepo;
        this.membershipService = membershipService;
        this.memberService = memberService;
        this.trainerService = trainerService;
        this.attendanceService = attendanceService;
        this.workoutService = workoutService;
    }

    @Transactional
    public DashboardSummary getDashboardSummary() {
        membershipService.syncExpiredMemberships();
        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(today);
        YearMonth prevMonth = currentMonth.minusMonths(1);

        long totalMembers = memberRepo.count();
        long activeMembers = membershipRepo.countActiveMembers(today);
        long expiredMembers = Math.max(0, totalMembers - activeMembers);
        long totalTrainers = trainerRepo.countByStatus(EntityStatus.ACTIVE);
        long todayAttendance = attendanceRepo.countByAttendanceDate(today);

        BigDecimal monthlyRevenue = getNetRevenue(currentMonth.getYear(), currentMonth.getMonthValue());
        BigDecimal previousMonthRevenue = getNetRevenue(prevMonth.getYear(), prevMonth.getMonthValue());
        BigDecimal pendingPayments = membershipRepo.sumPendingBalance();

        LocalDate soonCutoff = today.plusDays(7);
        long expiringSoon = membershipRepo.findByStatusOrderByEndDateAsc(MembershipStatus.ACTIVE).stream()
                .filter(m -> !m.getEndDate().isBefore(today) && !m.getEndDate().isAfter(soonCutoff))
                .count();

        List<MemberDtos.MemberResponse> recentMembers = memberRepo.findTop8ByOrderByCreatedAtDesc()
                .stream().map(memberService::toResponse).toList();

        List<MonthlyRevenuePoint> trend = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = currentMonth.minusMonths(i);
            trend.add(buildRevenuePoint(ym.getYear(), ym.getMonthValue()));
        }

        Map<String, Long> planDist = membershipRepo.findByStatusOrderByEndDateAsc(MembershipStatus.ACTIVE).stream()
                .collect(Collectors.groupingBy(m -> m.getPlan().getName(), LinkedHashMap::new, Collectors.counting()));

        return new DashboardSummary(
                totalMembers,
                activeMembers,
                expiredMembers,
                totalTrainers,
                todayAttendance,
                monthlyRevenue,
                previousMonthRevenue,
                pendingPayments,
                expiringSoon,
                recentMembers,
                trend,
                planDist
        );
    }

    @Transactional
    public MonthlyRevenuePoint getMonthlyRevenueReport(int year, int month) {
        return buildRevenuePoint(year, month);
    }

    @Transactional
    public List<MemberDtos.MemberResponse> getActiveMembersReport() {
        membershipService.syncExpiredMemberships();
        LocalDate today = LocalDate.now();
        Set<Long> activeIds = membershipRepo.findByStatusOrderByEndDateAsc(MembershipStatus.ACTIVE).stream()
                .filter(m -> !m.getEndDate().isBefore(today))
                .map(m -> m.getMember().getId())
                .collect(Collectors.toSet());
        return memberRepo.findAll().stream()
                .filter(m -> activeIds.contains(m.getId()))
                .map(memberService::toResponse)
                .toList();
    }

    @Transactional
    public List<MembershipDtos.MembershipResponse> getExpiredMembershipsReport() {
        membershipService.syncExpiredMemberships();
        return membershipRepo.findByStatusOrderByEndDateAsc(MembershipStatus.EXPIRED)
                .stream().map(membershipService::toMembershipResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MembershipDtos.MembershipResponse> getPendingPaymentsReport() {
        return membershipRepo.findWithPendingBalance()
                .stream().map(membershipService::toMembershipResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TrainerMemberReportRow> getTrainerWiseReport() {
        return trainerRepo.findAll().stream().map(t -> {
            List<TrainerAssignment> active = assignmentRepo.findByTrainerIdAndStatusOrderByStartDateDesc(t.getId(), "ACTIVE");
            List<String> names = active.stream().map(a -> a.getMember().getFullName()).toList();
            return new TrainerMemberReportRow(
                    t.getId(),
                    t.getName(),
                    t.getSpecialization(),
                    t.getStatus().name(),
                    active.size(),
                    names
            );
        }).toList();
    }

    @Transactional(readOnly = true)
    public MonthlyAttendanceSummary getMonthlyAttendanceReport(int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        List<Attendance> rows = attendanceRepo.findByAttendanceDateBetweenOrderByAttendanceDateDescCheckInTimeDesc(start, end);
        List<AttendanceDtos.AttendanceResponse> responses = rows.stream().map(attendanceService::toResponse).toList();

        Map<Long, List<Attendance>> byMember = rows.stream().collect(Collectors.groupingBy(a -> a.getMember().getId()));
        List<MemberAttendanceCount> counts = byMember.values().stream()
                .map(list -> new MemberAttendanceCount(
                        list.get(0).getMember().getId(),
                        list.get(0).getMember().getFullName(),
                        list.size()))
                .sorted(Comparator.comparingLong(MemberAttendanceCount::visitCount).reversed())
                .toList();

        return new MonthlyAttendanceSummary(year, month, rows.size(), byMember.size(), responses, counts);
    }

    @Transactional
    public MemberPortalSummary getMemberPortal(Long memberId) {
        membershipService.syncExpiredMemberships();
        MemberDtos.MemberResponse profile = memberService.getMemberById(memberId);
        MembershipDtos.MembershipResponse currentMs = membershipRepo.findTopByMemberIdOrderByEndDateDescIdDesc(memberId)
                .map(membershipService::toMembershipResponse).orElse(null);
        TrainerDtos.AssignmentResponse ta = assignmentRepo.findFirstByMemberIdAndStatusOrderByStartDateDesc(memberId, "ACTIVE")
                .map(trainerService::toAssignmentResponse).orElse(null);

        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        long totalAtt = attendanceRepo.countByMemberId(memberId);
        long monthAtt = attendanceRepo.findByMemberIdAndAttendanceDateBetweenOrderByAttendanceDateDescCheckInTimeDesc(
                memberId, monthStart, today).size();

        BigDecimal totalPaid = paymentRepo.findByMemberIdOrderByPaymentDateDescIdDesc(memberId).stream()
                .filter(p -> p.getPaymentStatus() == PaymentStatus.COMPLETED && p.getPaymentType() == PaymentType.PAYMENT)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRefunded = paymentRepo.findByMemberIdOrderByPaymentDateDescIdDesc(memberId).stream()
                .filter(p -> p.getPaymentStatus() == PaymentStatus.COMPLETED && p.getPaymentType() == PaymentType.REFUND)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pending = membershipRepo.findByMemberIdOrderByStartDateDescIdDesc(memberId).stream()
                .filter(m -> m.getStatus() != MembershipStatus.CANCELLED)
                .map(Membership::getBalanceAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new MemberPortalSummary(
                profile,
                currentMs,
                ta,
                totalAtt,
                monthAtt,
                totalPaid.subtract(totalRefunded).max(BigDecimal.ZERO),
                pending,
                workoutService.getMemberWorkouts(memberId),
                today
        );
    }

    private BigDecimal getNetRevenue(int year, int month) {
        return buildRevenuePoint(year, month).netRevenue();
    }

    private MonthlyRevenuePoint buildRevenuePoint(int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        BigDecimal gross = paymentRepo.sumCompletedPaymentsBetween(start, end);
        BigDecimal refunds = paymentRepo.sumRefundsBetween(start, end);
        String label = start.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + year;
        return new MonthlyRevenuePoint(label, year, month, gross, refunds, gross.subtract(refunds).max(BigDecimal.ZERO));
    }
}
