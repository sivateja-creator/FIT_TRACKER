package com.fittrack.repository;

import com.fittrack.entity.Membership;
import com.fittrack.entity.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MembershipRepository extends JpaRepository<Membership, Long> {
    List<Membership> findByMemberIdOrderByStartDateDescIdDesc(Long memberId);

    List<Membership> findByStatusOrderByEndDateAsc(MembershipStatus status);

    @Query("SELECT m FROM Membership m WHERE m.member.id = :memberId AND m.status = 'ACTIVE' " +
           "AND m.startDate <= :date AND m.endDate >= :date ORDER BY m.endDate DESC")
    List<Membership> findActiveByMemberOnDate(@Param("memberId") Long memberId, @Param("date") LocalDate date);

    @Query("SELECT m FROM Membership m WHERE m.status = 'ACTIVE' AND m.endDate < :date")
    List<Membership> findDueForExpiry(@Param("date") LocalDate date);

    @Query("SELECT m FROM Membership m WHERE m.status = 'ACTIVE' AND m.endDate = :date")
    List<Membership> findExpiringOn(@Param("date") LocalDate date);

    @Query("SELECT COUNT(DISTINCT m.member.id) FROM Membership m WHERE m.status = 'ACTIVE' AND m.endDate >= :today")
    long countActiveMembers(@Param("today") LocalDate today);

    @Query("SELECT COALESCE(SUM(m.balanceAmount), 0) FROM Membership m WHERE m.status <> 'CANCELLED' AND m.balanceAmount > 0")
    BigDecimal sumPendingBalance();

    @Query("SELECT m FROM Membership m WHERE m.status <> 'CANCELLED' AND m.balanceAmount > 0 ORDER BY m.endDate ASC")
    List<Membership> findWithPendingBalance();

    Optional<Membership> findTopByMemberIdOrderByEndDateDescIdDesc(Long memberId);
}
