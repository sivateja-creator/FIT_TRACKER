package com.fittrack.repository;

import com.fittrack.entity.EntityStatus;
import com.fittrack.entity.Trainer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TrainerRepository extends JpaRepository<Trainer, Long> {
    Optional<Trainer> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    List<Trainer> findByStatus(EntityStatus status);
    long countByStatus(EntityStatus status);
    List<Trainer> findBySpecializationIgnoreCase(String specialization);
}
