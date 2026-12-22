package com.fittrack.service;

import com.fittrack.dto.TrainerDtos.*;
import com.fittrack.entity.EntityStatus;
import com.fittrack.entity.Member;
import com.fittrack.entity.Trainer;
import com.fittrack.entity.TrainerAssignment;
import com.fittrack.exception.BusinessException;
import com.fittrack.exception.ConflictException;
import com.fittrack.exception.ResourceNotFoundException;
import com.fittrack.repository.MemberRepository;
import com.fittrack.repository.TrainerAssignmentRepository;
import com.fittrack.repository.TrainerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class TrainerService {

    private final TrainerRepository trainerRepo;
    private final MemberRepository memberRepo;
    private final TrainerAssignmentRepository assignmentRepo;

    public TrainerService(
            TrainerRepository trainerRepo,
            MemberRepository memberRepo,
            TrainerAssignmentRepository assignmentRepo) {
        this.trainerRepo = trainerRepo;
        this.memberRepo = memberRepo;
        this.assignmentRepo = assignmentRepo;
    }

    @Transactional
    public TrainerResponse createTrainer(TrainerRequest req) {
        String email = req.email().trim().toLowerCase();
        if (trainerRepo.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Trainer with email '" + email + "' already exists");
        }
        Trainer t = new Trainer();
        applyFields(t, req, email);
        t = trainerRepo.save(t);
        return toResponse(t);
    }

    @Transactional(readOnly = true)
    public List<TrainerResponse> getAllTrainers(EntityStatus status) {
        List<Trainer> list = status != null ? trainerRepo.findByStatus(status) : trainerRepo.findAll();
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TrainerResponse getTrainerById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public TrainerResponse updateTrainer(Long id, TrainerRequest req) {
        Trainer existing = findEntity(id);
        String email = req.email().trim().toLowerCase();
        if (trainerRepo.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Another trainer already uses email '" + email + "'");
        }
        applyFields(existing, req, email);
        existing = trainerRepo.save(existing);
        return toResponse(existing);
    }

    @Transactional
    public TrainerResponse deactivateTrainer(Long id) {
        Trainer existing = findEntity(id);
        existing.setStatus(EntityStatus.INACTIVE);
        existing = trainerRepo.save(existing);
        return toResponse(existing);
    }

    @Transactional
    public AssignmentResponse assignTrainer(AssignmentRequest req) {
        Member member = memberRepo.findById(req.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with ID: " + req.memberId()));
        Trainer trainer = findEntity(req.trainerId());

        if (trainer.getStatus() != EntityStatus.ACTIVE) {
            throw new BusinessException("Only ACTIVE trainers can be assigned to members");
        }

        LocalDate startDate = req.startDate() != null ? req.startDate() : LocalDate.now();
        if (req.endDate() != null && req.endDate().isBefore(startDate)) {
            throw new BusinessException("Assignment end date cannot be before start date");
        }

        // End any previous primary active assignment for this member
        assignmentRepo.findFirstByMemberIdAndStatusOrderByStartDateDesc(member.getId(), "ACTIVE")
                .ifPresent(prev -> {
                    prev.setStatus("ENDED");
                    prev.setEndDate(startDate);
                    assignmentRepo.save(prev);
                });

        TrainerAssignment ta = new TrainerAssignment();
        ta.setMember(member);
        ta.setTrainer(trainer);
        ta.setStartDate(startDate);
        ta.setEndDate(req.endDate());
        ta.setStatus("ACTIVE");
        ta.setNotes(req.notes());
        ta = assignmentRepo.save(ta);
        return toAssignmentResponse(ta);
    }

    /**
     * Real-world scenario #4: When a trainer leaves, reassign all active members
     * to another active trainer atomically while preserving historical assignments.
     */
    @Transactional
    public List<AssignmentResponse> reassignAllMembers(Long oldTrainerId, ReassignRequest req) {
        Trainer oldTrainer = findEntity(oldTrainerId);
        Trainer newTrainer = findEntity(req.newTrainerId());

        if (oldTrainer.getId().equals(newTrainer.getId())) {
            throw new BusinessException("Cannot reassign members to the same trainer");
        }
        if (newTrainer.getStatus() != EntityStatus.ACTIVE) {
            throw new BusinessException("Target trainer must be ACTIVE");
        }

        LocalDate today = LocalDate.now();
        List<TrainerAssignment> activeAssignments =
                assignmentRepo.findByTrainerIdAndStatusOrderByStartDateDesc(oldTrainerId, "ACTIVE");

        List<AssignmentResponse> result = new ArrayList<>();
        for (TrainerAssignment prev : activeAssignments) {
            prev.setStatus("ENDED");
            prev.setEndDate(today);
            prev.setNotes((prev.getNotes() != null ? prev.getNotes() + " | " : "") + "Reassigned to " + newTrainer.getName());
            assignmentRepo.save(prev);

            TrainerAssignment next = new TrainerAssignment();
            next.setMember(prev.getMember());
            next.setTrainer(newTrainer);
            next.setStartDate(today);
            next.setStatus("ACTIVE");
            next.setNotes(req.notes() != null && !req.notes().isBlank()
                    ? req.notes()
                    : "Reassigned from " + oldTrainer.getName());
            result.add(toAssignmentResponse(assignmentRepo.save(next)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> getTrainerAssignedMembers(Long trainerId) {
        findEntity(trainerId);
        return assignmentRepo.findByTrainerIdAndStatusOrderByStartDateDesc(trainerId, "ACTIVE")
                .stream().map(this::toAssignmentResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> getAllActiveAssignments() {
        return assignmentRepo.findByStatusOrderByStartDateDesc("ACTIVE")
                .stream().map(this::toAssignmentResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> getMemberAssignmentHistory(Long memberId) {
        return assignmentRepo.findByMemberIdOrderByStartDateDesc(memberId)
                .stream().map(this::toAssignmentResponse).toList();
    }

    public Trainer findEntity(Long id) {
        return trainerRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found with ID: " + id));
    }

    private void applyFields(Trainer t, TrainerRequest req, String normalizedEmail) {
        t.setName(req.name().trim());
        t.setEmail(normalizedEmail);
        t.setPhone(req.phone().trim());
        t.setSpecialization(req.specialization().trim());
        t.setExperienceYears(req.experienceYears() != null ? req.experienceYears() : 0);
        t.setSalary(req.salary() != null ? req.salary() : BigDecimal.ZERO);
        t.setJoiningDate(req.joiningDate() != null ? req.joiningDate() : (t.getJoiningDate() != null ? t.getJoiningDate() : LocalDate.now()));
        t.setAvailability(req.availability());
        if (req.status() != null) {
            t.setStatus(req.status());
        } else if (t.getStatus() == null) {
            t.setStatus(EntityStatus.ACTIVE);
        }
    }

    public TrainerResponse toResponse(Trainer t) {
        long activeCount = assignmentRepo.countByTrainerIdAndStatus(t.getId(), "ACTIVE");
        return new TrainerResponse(
                t.getId(),
                t.getName(),
                t.getEmail(),
                t.getPhone(),
                t.getSpecialization(),
                t.getExperienceYears(),
                t.getSalary(),
                t.getJoiningDate(),
                t.getAvailability(),
                t.getStatus(),
                activeCount
        );
    }

    public AssignmentResponse toAssignmentResponse(TrainerAssignment ta) {
        return new AssignmentResponse(
                ta.getId(),
                ta.getMember().getId(),
                ta.getMember().getFullName(),
                ta.getMember().getEmail(),
                ta.getTrainer().getId(),
                ta.getTrainer().getName(),
                ta.getTrainer().getSpecialization(),
                ta.getStartDate(),
                ta.getEndDate(),
                ta.getStatus(),
                ta.getNotes()
        );
    }
}
