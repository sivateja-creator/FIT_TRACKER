package com.fittrack.service;

import com.fittrack.dto.MembershipDtos.*;
import com.fittrack.entity.*;
import com.fittrack.exception.BusinessException;
import com.fittrack.exception.ConflictException;
import com.fittrack.exception.ResourceNotFoundException;
import com.fittrack.repository.MemberRepository;
import com.fittrack.repository.MembershipPlanRepository;
import com.fittrack.repository.MembershipRepository;
import com.fittrack.repository.PaymentRepository;
import com.fittrack.security.CurrentUser;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class MembershipService {

    private final MembershipPlanRepository planRepo;
    private final MembershipRepository membershipRepo;
    private final MemberRepository memberRepo;
    private final PaymentRepository paymentRepo;
    private final CurrentUser currentUser;

    public MembershipService(
            MembershipPlanRepository planRepo,
            MembershipRepository membershipRepo,
            MemberRepository memberRepo,
            PaymentRepository paymentRepo,
            CurrentUser currentUser) {
        this.planRepo = planRepo;
        this.membershipRepo = membershipRepo;
        this.memberRepo = memberRepo;
        this.paymentRepo = paymentRepo;
        this.currentUser = currentUser;
    }

    // ---------- Plan Management ----------

    @Transactional
    public PlanResponse createPlan(PlanRequest req) {
        String name = req.name().trim();
        if (planRepo.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Membership plan '" + name + "' already exists");
        }
        MembershipPlan p = new MembershipPlan();
        p.setName(name);
        p.setDurationDays(req.durationDays());
        p.setPrice(req.price());
        p.setDescription(req.description());
        p.setActive(req.active() != null ? req.active() : true);
        return toPlanResponse(planRepo.save(p));
    }

    @Transactional(readOnly = true)
    public List<PlanResponse> getAllPlans(boolean activeOnly) {
        List<MembershipPlan> plans = activeOnly
                ? planRepo.findByActiveTrueOrderByDurationDaysAsc()
                : planRepo.findAll();
        return plans.stream().map(this::toPlanResponse).toList();
    }

    @Transactional
    public PlanResponse updatePlan(Long id, PlanRequest req) {
        MembershipPlan p = planRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found with ID: " + id));
        String name = req.name().trim();
        if (planRepo.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Another plan already uses name '" + name + "'");
        }
        p.setName(name);
        p.setDurationDays(req.durationDays());
        p.setPrice(req.price());
        p.setDescription(req.description());
        if (req.active() != null) {
            p.setActive(req.active());
        }
        return toPlanResponse(planRepo.save(p));
    }

    @Transactional
    public void deactivatePlan(Long id) {
        MembershipPlan p = planRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found with ID: " + id));
        p.setActive(false);
        planRepo.save(p);
    }

    // ---------- Subscription Management ----------

    @Transactional
    public MembershipResponse createMembership(CreateMembershipRequest req) {
        syncExpiredMemberships();
        Member member = memberRepo.findById(req.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with ID: " + req.memberId()));
        MembershipPlan plan = planRepo.findById(req.planId())
                .orElseThrow(() -> new ResourceNotFoundException("Membership plan not found with ID: " + req.planId()));

        if (!Boolean.TRUE.equals(plan.getActive())) {
            throw new BusinessException("Selected membership plan is no longer offered");
        }
        if (member.getStatus() != EntityStatus.ACTIVE) {
            member.setStatus(EntityStatus.ACTIVE);
            memberRepo.save(member);
        }

        LocalDate startDate = req.startDate() != null ? req.startDate() : LocalDate.now();
        // Inclusive date policy: 21-12-2026 + (30 - 1) days = 19-01-2027 (30 full days inclusive)
        LocalDate endDate = startDate.plusDays(plan.getDurationDays() - 1L);

        Membership ms = new Membership();
        ms.setMember(member);
        ms.setPlan(plan);
        ms.setStartDate(startDate);
        ms.setEndDate(endDate);
        ms.setPlanPrice(plan.getPrice());
        ms.setPaidAmount(BigDecimal.ZERO);
        ms.setBalanceAmount(plan.getPrice());
        ms.setPaymentStatus(MembershipPaymentStatus.PENDING);
        ms.setStatus(endDate.isBefore(LocalDate.now()) ? MembershipStatus.EXPIRED : MembershipStatus.ACTIVE);
        ms.setNotes(req.notes());
        ms = membershipRepo.save(ms);

        // Optional initial full or partial payment
        if (req.initialPayment() != null && req.initialPayment().compareTo(BigDecimal.ZERO) > 0) {
            if (req.initialPayment().compareTo(plan.getPrice()) > 0) {
                throw new BusinessException("Initial payment cannot exceed plan price of " + plan.getPrice());
            }
            PaymentMethod method = req.paymentMethod() != null ? req.paymentMethod() : PaymentMethod.CASH;
            Payment payment = new Payment();
            payment.setMember(member);
            payment.setMembership(ms);
            payment.setAmount(req.initialPayment());
            payment.setPaymentDate(LocalDate.now());
            payment.setPaymentMethod(method);
            payment.setTransactionReference(req.transactionReference());
            payment.setPaymentStatus(PaymentStatus.COMPLETED);
            payment.setPaymentType(PaymentType.PAYMENT);
            payment.setReceiptNumber(generateReceiptNumber());
            payment.setNotes("Initial subscription payment for " + plan.getName());
            payment.setRecordedBy(currentUser.email());
            paymentRepo.save(payment);

            recalculateMembershipPaymentState(ms);
        }

        return toMembershipResponse(ms);
    }

    /**
     * Real-world scenario #5: Renewal always creates a NEW Membership record
     * while preserving every previous subscription for full history.
     */
    @Transactional
    public MembershipResponse renewMembership(Long memberId, RenewMembershipRequest req) {
        syncExpiredMemberships();
        LocalDate start = req.startDate();
        if (start == null) {
            LocalDate today = LocalDate.now();
            List<Membership> active = membershipRepo.findActiveByMemberOnDate(memberId, today);
            if (!active.isEmpty()) {
                start = active.get(0).getEndDate().plusDays(1);
            } else {
                start = today;
            }
        }
        return createMembership(new CreateMembershipRequest(
                memberId,
                req.planId(),
                start,
                req.initialPayment(),
                req.paymentMethod(),
                req.transactionReference(),
                req.notes() != null ? req.notes() : "Membership renewal"
        ));
    }

    @Transactional
    public List<MembershipResponse> getAllMemberships(MembershipStatus status) {
        syncExpiredMemberships();
        List<Membership> list = status != null
                ? membershipRepo.findByStatusOrderByEndDateAsc(status)
                : membershipRepo.findAll();
        return list.stream().map(this::toMembershipResponse).toList();
    }

    @Transactional
    public List<MembershipResponse> getMemberMemberships(Long memberId) {
        syncExpiredMemberships();
        return membershipRepo.findByMemberIdOrderByStartDateDescIdDesc(memberId)
                .stream().map(this::toMembershipResponse).toList();
    }

    @Transactional
    public MembershipResponse cancelMembership(Long id) {
        Membership ms = membershipRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found with ID: " + id));
        ms.setStatus(MembershipStatus.CANCELLED);
        return toMembershipResponse(membershipRepo.save(ms));
    }

    /**
     * Real-world scenario #1: Auto-mark expired memberships.
     * Runs hourly via scheduler and on-demand before key queries.
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public int syncExpiredMemberships() {
        return expireDueMemberships(LocalDate.now(), false);
    }

    @Transactional
    public int expireDueMemberships(LocalDate asOfDate, boolean includeToday) {
        LocalDate target = asOfDate != null ? asOfDate : LocalDate.now();
        List<Membership> due = includeToday
                ? membershipRepo.findAll().stream()
                    .filter(m -> m.getStatus() == MembershipStatus.ACTIVE && !m.getEndDate().isAfter(target))
                    .toList()
                : membershipRepo.findDueForExpiry(target);
        for (Membership m : due) {
            m.setStatus(MembershipStatus.EXPIRED);
            membershipRepo.save(m);
        }
        return due.size();
    }

    @Transactional
    public void recalculateMembershipPaymentState(Membership ms) {
        BigDecimal paid = paymentRepo.sumPaymentsForMembership(ms.getId());
        BigDecimal refunded = paymentRepo.sumRefundsForMembership(ms.getId());
        BigDecimal netPaid = paid.subtract(refunded).max(BigDecimal.ZERO);
        BigDecimal balance = ms.getPlanPrice().subtract(netPaid).max(BigDecimal.ZERO);
        ms.setPaidAmount(netPaid);
        ms.setBalanceAmount(balance);
        if (netPaid.compareTo(BigDecimal.ZERO) == 0) {
            ms.setPaymentStatus(MembershipPaymentStatus.PENDING);
        } else if (balance.compareTo(BigDecimal.ZERO) == 0) {
            ms.setPaymentStatus(MembershipPaymentStatus.PAID);
        } else {
            ms.setPaymentStatus(MembershipPaymentStatus.PARTIAL);
        }
        membershipRepo.save(ms);
    }

    public static String generateReceiptNumber() {
        String datePart = LocalDate.now().toString().replace("-", "");
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "RCP-" + datePart + "-" + randomPart;
    }

    public PlanResponse toPlanResponse(MembershipPlan p) {
        return new PlanResponse(p.getId(), p.getName(), p.getDurationDays(), p.getPrice(), p.getDescription(), p.getActive());
    }

    public MembershipResponse toMembershipResponse(Membership m) {
        long daysRemaining = m.getStatus() == MembershipStatus.ACTIVE
                ? Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), m.getEndDate()) + 1)
                : 0;
        return new MembershipResponse(
                m.getId(),
                m.getMember().getId(),
                m.getMember().getFullName(),
                m.getMember().getEmail(),
                m.getPlan().getId(),
                m.getPlan().getName(),
                m.getPlan().getDurationDays(),
                m.getStartDate(),
                m.getEndDate(),
                m.getPlanPrice(),
                m.getPaidAmount(),
                m.getBalanceAmount(),
                m.getStatus(),
                m.getPaymentStatus(),
                daysRemaining,
                m.getNotes()
        );
    }
}
