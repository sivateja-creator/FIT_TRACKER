package com.fittrack.repository;

import com.fittrack.entity.EntityStatus;
import com.fittrack.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    List<Member> findByStatus(EntityStatus status);
    long countByStatus(EntityStatus status);
    List<Member> findTop8ByOrderByCreatedAtDesc();
    List<Member> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPhoneContaining(
            String name, String email, String phone);
}
