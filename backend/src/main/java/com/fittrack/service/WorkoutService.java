package com.fittrack.service;

import com.fittrack.dto.WorkoutDtos.*;
import com.fittrack.entity.Member;
import com.fittrack.entity.Trainer;
import com.fittrack.entity.WorkoutExercise;
import com.fittrack.entity.WorkoutPlan;
import com.fittrack.exception.ResourceNotFoundException;
import com.fittrack.repository.MemberRepository;
import com.fittrack.repository.TrainerRepository;
import com.fittrack.repository.WorkoutPlanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class WorkoutService {

    private final WorkoutPlanRepository workoutRepo;
    private final MemberRepository memberRepo;
    private final TrainerRepository trainerRepo;

    public WorkoutService(
            WorkoutPlanRepository workoutRepo,
            MemberRepository memberRepo,
            TrainerRepository trainerRepo) {
        this.workoutRepo = workoutRepo;
        this.memberRepo = memberRepo;
        this.trainerRepo = trainerRepo;
    }

    @Transactional
    public WorkoutPlanResponse createWorkout(WorkoutPlanRequest req) {
        Member member = memberRepo.findById(req.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with ID: " + req.memberId()));
        Trainer trainer = trainerRepo.findById(req.trainerId())
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found with ID: " + req.trainerId()));

        WorkoutPlan wp = new WorkoutPlan();
        wp.setMember(member);
        wp.setTrainer(trainer);
        wp.setWorkoutName(req.workoutName().trim());
        wp.setWorkoutDate(req.workoutDate() != null ? req.workoutDate() : LocalDate.now());
        wp.setInstructions(req.instructions());
        wp.setStatus(req.status() != null && !req.status().isBlank() ? req.status() : "ACTIVE");

        List<WorkoutExercise> exercises = req.exercises().stream().map(this::toExerciseEntity).toList();
        wp.replaceExercises(exercises);

        return toResponse(workoutRepo.save(wp));
    }

    @Transactional
    public WorkoutPlanResponse updateWorkout(Long id, WorkoutPlanRequest req) {
        WorkoutPlan wp = workoutRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Workout plan not found with ID: " + id));
        Member member = memberRepo.findById(req.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with ID: " + req.memberId()));
        Trainer trainer = trainerRepo.findById(req.trainerId())
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found with ID: " + req.trainerId()));

        wp.setMember(member);
        wp.setTrainer(trainer);
        wp.setWorkoutName(req.workoutName().trim());
        wp.setWorkoutDate(req.workoutDate() != null ? req.workoutDate() : wp.getWorkoutDate());
        wp.setInstructions(req.instructions());
        if (req.status() != null && !req.status().isBlank()) {
            wp.setStatus(req.status());
        }
        wp.replaceExercises(req.exercises().stream().map(this::toExerciseEntity).toList());
        return toResponse(workoutRepo.save(wp));
    }

    @Transactional(readOnly = true)
    public List<WorkoutPlanResponse> getAllWorkouts() {
        return workoutRepo.findAllByOrderByWorkoutDateDescIdDesc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<WorkoutPlanResponse> getMemberWorkouts(Long memberId) {
        return workoutRepo.findByMemberIdOrderByWorkoutDateDescIdDesc(memberId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<WorkoutPlanResponse> getTrainerWorkouts(Long trainerId) {
        return workoutRepo.findByTrainerIdOrderByWorkoutDateDescIdDesc(trainerId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public void deleteWorkout(Long id) {
        if (!workoutRepo.existsById(id)) {
            throw new ResourceNotFoundException("Workout plan not found with ID: " + id);
        }
        workoutRepo.deleteById(id);
    }

    private WorkoutExercise toExerciseEntity(ExerciseDto dto) {
        WorkoutExercise ex = new WorkoutExercise();
        ex.setExerciseName(dto.exerciseName().trim());
        ex.setSets(dto.sets());
        ex.setRepetitions(dto.repetitions());
        ex.setRestSeconds(dto.restSeconds() != null ? dto.restSeconds() : 60);
        ex.setNotes(dto.notes());
        return ex;
    }

    public WorkoutPlanResponse toResponse(WorkoutPlan wp) {
        List<ExerciseDto> exercises = wp.getExercises().stream()
                .map(e -> new ExerciseDto(
                        e.getId(),
                        e.getExerciseName(),
                        e.getSets(),
                        e.getRepetitions(),
                        e.getRestSeconds(),
                        e.getNotes()
                ))
                .toList();
        return new WorkoutPlanResponse(
                wp.getId(),
                wp.getMember().getId(),
                wp.getMember().getFullName(),
                wp.getTrainer().getId(),
                wp.getTrainer().getName(),
                wp.getWorkoutName(),
                wp.getWorkoutDate(),
                wp.getInstructions(),
                wp.getStatus(),
                exercises
        );
    }
}
