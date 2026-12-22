package com.fittrack.service;

import com.fittrack.dto.PaymentDtos.*;
import com.fittrack.entity.*;
import com.fittrack.exception.BusinessException;
import com.fittrack.exception.ResourceNotFoundException;
import com.fittrack.repository.MemberRepository;
import com.fittrack.repository.MembershipRepository;
import com.fittrack.repository.PaymentRepository;
import com.fittrack.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepo;
    private final MembershipRepository membershipRepo;
    private final MemberRepository memberRepo;
    private final MembershipService membershipService;
    private final CurrentUser currentUser;

    public PaymentService(
            PaymentRepository paymentRepo,
            MembershipRepository membershipRepo,
            MemberRepository memberRepo,
            MembershipService membershipService,
            CurrentUser currentUser) {
        this.paymentRepo = paymentRepo;
        this.membershipRepo = membershipRepo;
        this.memberRepo = memberRepo;
        this.membershipService = membershipService;
        this.currentUser = currentUser;
    }

    /**
     * Supports full and partial payments. Maintains remaining balance accurately.
     */
    @Transactional
    public PaymentResponse recordPayment(RecordPaymentRequest req) {
        Membership ms = membershipRepo.findById(req.membershipId())
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found with ID: " + req.membershipId()));

        if (ms.getStatus() == MembershipStatus.CANCELLED) {
            throw new BusinessException("Cannot record payment for a CANCELLED membership");
        }
        if (ms.getBalanceAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("This membership is already fully paid");
        }
        if (req.amount().compareTo(ms.getBalanceAmount()) > 0) {
            throw new BusinessException("Payment amount (₹" + req.amount()
                    + ") exceeds remaining balance (₹" + ms.getBalanceAmount() + ")");
        }

        Payment payment = new Payment();
        payment.setMember(ms.getMember());
        payment.setMembership(ms);
        payment.setAmount(req.amount());
        payment.setPaymentDate(req.paymentDate() != null ? req.paymentDate() : LocalDate.now());
        payment.setPaymentMethod(req.paymentMethod());
        payment.setTransactionReference(req.transactionReference());
        payment.setPaymentStatus(PaymentStatus.COMPLETED);
        payment.setPaymentType(PaymentType.PAYMENT);
        payment.setReceiptNumber(MembershipService.generateReceiptNumber());
        payment.setNotes(req.notes());
        payment.setRecordedBy(currentUser.email());
        payment = paymentRepo.save(payment);

        membershipService.recalculateMembershipPaymentState(ms);
        return toResponse(payment);
    }

    /**
     * Financial records are never deleted casually. Refunds create a linked REFUND ledger
     * entry and recalculate the membership's paid & balance amounts.
     */
    @Transactional
    public PaymentResponse refundPayment(Long paymentId, RefundRequest req) {
        Payment original = paymentRepo.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with ID: " + paymentId));

        if (original.getPaymentType() != PaymentType.PAYMENT) {
            throw new BusinessException("Only original PAYMENT entries can be refunded");
        }
        if (original.getPaymentStatus() == PaymentStatus.CANCELLED) {
            throw new BusinessException("Cannot refund a CANCELLED payment");
        }

        BigDecimal alreadyRefunded = paymentRepo.sumRefundsForPayment(original.getId());
        BigDecimal maxRefundable = original.getAmount().subtract(alreadyRefunded);
        if (req.amount().compareTo(maxRefundable) > 0) {
            throw new BusinessException("Refund amount exceeds refundable limit of ₹" + maxRefundable);
        }

        Payment refund = new Payment();
        refund.setMember(original.getMember());
        refund.setMembership(original.getMembership());
        refund.setAmount(req.amount());
        refund.setPaymentDate(LocalDate.now());
        refund.setPaymentMethod(req.paymentMethod() != null ? req.paymentMethod() : original.getPaymentMethod());
        refund.setTransactionReference(req.transactionReference());
        refund.setPaymentStatus(PaymentStatus.COMPLETED);
        refund.setPaymentType(PaymentType.REFUND);
        refund.setRelatedPayment(original);
        refund.setReceiptNumber(MembershipService.generateReceiptNumber().replace("RCP-", "RFD-"));
        refund.setNotes("Refund for " + original.getReceiptNumber() + ": " + req.reason().trim());
        refund.setRecordedBy(currentUser.email());
        refund = paymentRepo.save(refund);

        if (alreadyRefunded.add(req.amount()).compareTo(original.getAmount()) >= 0) {
            original.setPaymentStatus(PaymentStatus.REFUNDED);
            paymentRepo.save(original);
        }

        membershipService.recalculateMembershipPaymentState(original.getMembership());
        return toResponse(refund);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {
        return paymentRepo.findAllByOrderByPaymentDateDescIdDesc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long id) {
        Payment p = paymentRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with ID: " + id));
        return toResponse(p);
    }

    @Transactional(readOnly = true)
    public MemberPaymentHistoryResponse getMemberPaymentHistory(Long memberId) {
        Member member = memberRepo.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with ID: " + memberId));

        List<Payment> list = paymentRepo.findByMemberIdOrderByPaymentDateDescIdDesc(memberId);
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalRefunded = BigDecimal.ZERO;
        for (Payment p : list) {
            if (p.getPaymentStatus() == PaymentStatus.CANCELLED) continue;
            if (p.getPaymentType() == PaymentType.PAYMENT &&
                    (p.getPaymentStatus() == PaymentStatus.COMPLETED || p.getPaymentStatus() == PaymentStatus.REFUNDED)) {
                totalPaid = totalPaid.add(p.getAmount());
            } else if (p.getPaymentType() == PaymentType.REFUND && p.getPaymentStatus() == PaymentStatus.COMPLETED) {
                totalRefunded = totalRefunded.add(p.getAmount());
            }
        }

        BigDecimal pendingBalance = membershipRepo.findByMemberIdOrderByStartDateDescIdDesc(memberId).stream()
                .filter(m -> m.getStatus() != MembershipStatus.CANCELLED)
                .map(Membership::getBalanceAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new MemberPaymentHistoryResponse(
                member.getId(),
                member.getFullName(),
                totalPaid,
                totalRefunded,
                totalPaid.subtract(totalRefunded).max(BigDecimal.ZERO),
                pendingBalance,
                list.stream().map(this::toResponse).toList()
        );
    }

    public BigDecimal calculateMonthlyNetRevenue(int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        BigDecimal gross = paymentRepo.sumCompletedPaymentsBetween(start, end);
        BigDecimal refunds = paymentRepo.sumRefundsBetween(start, end);
        return gross.subtract(refunds).max(BigDecimal.ZERO);
    }

    public PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(
                p.getId(),
                p.getMember().getId(),
                p.getMember().getFullName(),
                p.getMember().getEmail(),
                p.getMembership().getId(),
                p.getMembership().getPlan().getName(),
                p.getAmount(),
                p.getPaymentDate(),
                p.getPaymentMethod(),
                p.getTransactionReference(),
                p.getPaymentStatus(),
                p.getPaymentType(),
                p.getRelatedPayment() != null ? p.getRelatedPayment().getId() : null,
                p.getReceiptNumber(),
                p.getNotes(),
                p.getRecordedBy(),
                p.getMembership().getBalanceAmount()
        );
    }
}
