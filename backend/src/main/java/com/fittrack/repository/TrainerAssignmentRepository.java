package com.fittrack.repository;

import com.fittrack.entity.TrainerAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TrainerAssignmentRepository extends JpaRepository<TrainerAssignment, Long> {
    Optional<TrainerAssignment> findFirstByMemberIdAndStatusOrderByStartDateDesc(Long memberId, String status);
    List<TrainerAssignment> findByTrainerIdAndStatusOrderByStartDateDesc(Long trainerId, String status);
    List<TrainerAssignment> findByMemberIdOrderByStartDateDesc(Long memberId);
    List<TrainerAssignment> findByStatusOrderByStartDateDesc(String status);
    long countByTrainerIdAndStatus(Long trainerId, String status);
}
