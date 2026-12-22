package com.fittrack.repository;

import com.fittrack.entity.Payment;
import com.fittrack.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findAllByOrderByPaymentDateDescIdDesc();
    List<Payment> findByMemberIdOrderByPaymentDateDescIdDesc(Long memberId);
    List<Payment> findByMembershipIdOrderByPaymentDateAscIdAsc(Long membershipId);
    List<Payment> findByPaymentDateBetweenOrderByPaymentDateDescIdDesc(LocalDate start, LocalDate end);
    List<Payment> findByPaymentStatus(PaymentStatus status);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.paymentType = 'PAYMENT' AND p.paymentStatus = 'COMPLETED' " +
           "AND p.paymentDate BETWEEN :start AND :end")
    BigDecimal sumCompletedPaymentsBetween(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.paymentType = 'REFUND' AND p.paymentStatus = 'COMPLETED' " +
           "AND p.paymentDate BETWEEN :start AND :end")
    BigDecimal sumRefundsBetween(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.membership.id = :membershipId AND p.paymentType = 'PAYMENT' AND p.paymentStatus = 'COMPLETED'")
    BigDecimal sumPaymentsForMembership(@Param("membershipId") Long membershipId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.membership.id = :membershipId AND p.paymentType = 'REFUND' AND p.paymentStatus = 'COMPLETED'")
    BigDecimal sumRefundsForMembership(@Param("membershipId") Long membershipId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.relatedPayment.id = :paymentId AND p.paymentType = 'REFUND' AND p.paymentStatus = 'COMPLETED'")
    BigDecimal sumRefundsForPayment(@Param("paymentId") Long paymentId);
}
