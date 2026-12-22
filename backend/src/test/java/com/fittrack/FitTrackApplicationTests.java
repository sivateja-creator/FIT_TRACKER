package com.fittrack;

import com.fittrack.dto.AttendanceDtos.*;
import com.fittrack.dto.MemberDtos.*;
import com.fittrack.dto.MembershipDtos.*;
import com.fittrack.dto.PaymentDtos.*;
import com.fittrack.dto.TrainerDtos.*;
import com.fittrack.dto.WorkoutDtos.*;
import com.fittrack.entity.*;
import com.fittrack.exception.BusinessException;
import com.fittrack.exception.ConflictException;
import com.fittrack.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.context.support.WithSecurityContextTestExecutionListener;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.support.DirtiesContextTestExecutionListener;
import org.springframework.test.context.transaction.TransactionalTestExecutionListener;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestExecutionListeners(
        listeners = {
                DependencyInjectionTestExecutionListener.class,
                DirtiesContextTestExecutionListener.class,
                TransactionalTestExecutionListener.class,
                WithSecurityContextTestExecutionListener.class
        },
        mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS
)
class FitTrackApplicationTests {

    @Autowired private MemberService memberService;
    @Autowired private TrainerService trainerService;
    @Autowired private MembershipService membershipService;
    @Autowired private AttendanceService attendanceService;
    @Autowired private PaymentService paymentService;
    @Autowired private WorkoutService workoutService;
    @Autowired private DashboardService dashboardService;

    @Test
    @WithMockUser(username = "admin@powerfit.in", roles = "ADMIN")
    void memberCrudAndUniqueEmailValidation() {
        MemberResponse created = memberService.createMember(new MemberRequest(
                "Test Member", "unique1@powerfit.in", "9845099991", "MALE",
                LocalDate.of(1995, 5, 1), "Bengaluru", LocalDate.now(),
                175.0, 70.0, "Emergency - 9845099900", EntityStatus.ACTIVE
        ));
        assertNotNull(created.id());
        assertEquals(22.9, created.bmi());

        // Duplicate email rejected
        assertThrows(ConflictException.class, () -> memberService.createMember(new MemberRequest(
                "Duplicate", "UNIQUE1@powerfit.in", "9845099992", "FEMALE",
                null, null, null, null, null, null, null
        )));

        // Soft deactivation preserves record
        MemberResponse deactivated = memberService.deactivateMember(created.id());
        assertEquals(EntityStatus.INACTIVE, deactivated.status());
        assertNotNull(memberService.getMemberById(created.id()));
    }

    @Test
    @WithMockUser(username = "admin@powerfit.in", roles = "ADMIN")
    void scenario1And5_autoExpiryAndRenewalPreservesHistory() {
        PlanResponse plan = membershipService.createPlan(
                new PlanRequest("Test Monthly", 30, new BigDecimal("1000.00"), "30 day plan", true));
        MemberResponse member = memberService.createMember(new MemberRequest(
                "Renew User", "renew@powerfit.in", "9845099911", "FEMALE",
                null, null, LocalDate.now().minusDays(40), 165.0, 60.0, null, EntityStatus.ACTIVE));

        // Past membership already ended -> auto marked expired
        MembershipResponse oldMs = membershipService.createMembership(new CreateMembershipRequest(
                member.id(), plan.id(), LocalDate.now().minusDays(35),
                new BigDecimal("1000.00"), PaymentMethod.UPI, "UPI-1", null));
        assertEquals(MembershipStatus.EXPIRED, oldMs.status());

        // Membership ending today expires when includeToday=true
        MembershipResponse expiringToday = membershipService.createMembership(new CreateMembershipRequest(
                member.id(), plan.id(), LocalDate.now().minusDays(29),
                new BigDecimal("1000.00"), PaymentMethod.CASH, null, null));
        assertEquals(LocalDate.now(), expiringToday.endDate());
        int marked = membershipService.expireDueMemberships(LocalDate.now(), true);
        assertTrue(marked >= 1);

        // Renew creates NEW record without deleting old history
        MembershipResponse renewed = membershipService.renewMembership(member.id(), new RenewMembershipRequest(
                plan.id(), LocalDate.now(), new BigDecimal("1000.00"), PaymentMethod.UPI, "UPI-RENEW", "Renewal"));
        assertEquals(MembershipStatus.ACTIVE, renewed.status());
        assertEquals(3, membershipService.getMemberMemberships(member.id()).size());
    }

    @Test
    @WithMockUser(username = "reception@powerfit.in", roles = "RECEPTIONIST")
    void scenario2And6_attendanceValidationAndCorrectionAuditTrail() {
        PlanResponse plan = membershipService.createPlan(
                new PlanRequest("Att Monthly", 30, new BigDecimal("1000.00"), "desc", true));
        MemberResponse noPlanMember = memberService.createMember(new MemberRequest(
                "No Plan", "noplan@powerfit.in", "9845099921", "MALE",
                null, null, LocalDate.now(), null, null, null, EntityStatus.ACTIVE));

        // Scenario 2: Check-in without active membership rejected
        assertThrows(BusinessException.class, () ->
                attendanceService.checkIn(new CheckInRequest(noPlanMember.id(), LocalDate.now(), LocalTime.of(7, 0))));

        // Create active membership and check in
        membershipService.createMembership(new CreateMembershipRequest(
                noPlanMember.id(), plan.id(), LocalDate.now(),
                new BigDecimal("1000.00"), PaymentMethod.CASH, null, null));
        AttendanceResponse ci = attendanceService.checkIn(
                new CheckInRequest(noPlanMember.id(), LocalDate.now(), LocalTime.of(7, 0)));
        assertEquals(AttendanceStatus.CHECKED_IN, ci.status());

        // Prevent double check-in without checking out
        assertThrows(ConflictException.class, () ->
                attendanceService.checkIn(new CheckInRequest(noPlanMember.id(), LocalDate.now(), LocalTime.of(8, 0))));

        // Scenario 6: Correction records audit trail
        AttendanceResponse corrected = attendanceService.correctAttendance(
                ci.id(), new CorrectionRequest(LocalTime.of(8, 30), "Member forgot to check out"));
        assertEquals(AttendanceStatus.CORRECTED, corrected.status());
        assertEquals(90L, corrected.durationMinutes());
        List<AuditLogResponse> logs = attendanceService.getAuditLogs(ci.id());
        assertEquals(1, logs.size());
        assertEquals("Member forgot to check out", logs.get(0).reason());
    }

    @Test
    @WithMockUser(username = "admin@powerfit.in", roles = "ADMIN")
    void scenario3And7And8_partialPaymentsRefundsAndRevenue() {
        PlanResponse plan = membershipService.createPlan(
                new PlanRequest("Revenue Plan", 90, new BigDecimal("2500.00"), "Quarterly", true));
        MemberResponse member = memberService.createMember(new MemberRequest(
                "Pay User", "pay@powerfit.in", "9845099931", "MALE",
                null, null, LocalDate.now(), null, null, null, EntityStatus.ACTIVE));

        // Partial initial payment: ₹1,000 of ₹2,500
        MembershipResponse ms = membershipService.createMembership(new CreateMembershipRequest(
                member.id(), plan.id(), LocalDate.now(),
                new BigDecimal("1000.00"), PaymentMethod.UPI, "REF-1", null));
        assertEquals(MembershipPaymentStatus.PARTIAL, ms.paymentStatus());
        assertEquals(0, new BigDecimal("1500.00").compareTo(ms.balanceAmount()));

        // Second partial payment: ₹1,500 clears balance
        PaymentResponse second = paymentService.recordPayment(new RecordPaymentRequest(
                ms.id(), new BigDecimal("1500.00"), LocalDate.now(), PaymentMethod.DEBIT_CARD, "REF-2", "Balance"));
        assertEquals(0, BigDecimal.ZERO.compareTo(second.membershipBalanceAfter()));

        // Refund ₹500 -> balance becomes ₹500, ledger preserved
        PaymentResponse refund = paymentService.refundPayment(second.id(), new RefundRequest(
                new BigDecimal("500.00"), PaymentMethod.UPI, "REF-RFD", "Partial goodwill refund"));
        assertEquals(PaymentType.REFUND, refund.paymentType());

        MemberPaymentHistoryResponse hist = paymentService.getMemberPaymentHistory(member.id());
        assertEquals(0, new BigDecimal("2000.00").compareTo(hist.netPaid()));
        assertEquals(0, new BigDecimal("500.00").compareTo(hist.pendingBalance()));
        assertEquals(3, hist.transactions().size());

        LocalDate today = LocalDate.now();
        BigDecimal netRev = paymentService.calculateMonthlyNetRevenue(today.getYear(), today.getMonthValue());
        assertTrue(netRev.compareTo(new BigDecimal("2000.00")) >= 0);
    }

    @Test
    @WithMockUser(username = "admin@powerfit.in", roles = "ADMIN")
    void scenario4_trainerReassignmentAndWorkouts() {
        TrainerResponse t1 = trainerService.createTrainer(new TrainerRequest(
                "Coach One", "coach1@powerfit.in", "9876500001", "Weight Training", 5,
                new BigDecimal("40000"), LocalDate.now(), "Morning", EntityStatus.ACTIVE));
        TrainerResponse t2 = trainerService.createTrainer(new TrainerRequest(
                "Coach Two", "coach2@powerfit.in", "9876500002", "Strength Training", 6,
                new BigDecimal("45000"), LocalDate.now(), "Evening", EntityStatus.ACTIVE));
        MemberResponse m = memberService.createMember(new MemberRequest(
                "Client One", "client1@powerfit.in", "9845099941", "FEMALE",
                null, null, LocalDate.now(), null, null, null, EntityStatus.ACTIVE));

        trainerService.assignTrainer(new AssignmentRequest(m.id(), t1.id(), LocalDate.now(), null, "Initial"));
        assertEquals(1, trainerService.getTrainerAssignedMembers(t1.id()).size());

        trainerService.deactivateTrainer(t1.id());
        List<AssignmentResponse> moved = trainerService.reassignAllMembers(t1.id(), new ReassignRequest(t2.id(), "Coach left"));
        assertEquals(1, moved.size());
        assertEquals(t2.id(), moved.get(0).trainerId());
        assertEquals(0, trainerService.getTrainerAssignedMembers(t1.id()).size());
        assertEquals(1, trainerService.getTrainerAssignedMembers(t2.id()).size());

        WorkoutPlanResponse wp = workoutService.createWorkout(new WorkoutPlanRequest(
                m.id(), t2.id(), "Upper Body", LocalDate.now(), "Keep good form", "ACTIVE",
                List.of(new ExerciseDto(null, "Bench Press", 3, 12, 60, "Warmup first"))));
        assertEquals(1, workoutService.getMemberWorkouts(m.id()).size());
        assertEquals("Bench Press", wp.exercises().get(0).exerciseName());
        assertNotNull(dashboardService.getDashboardSummary());
    }
}
