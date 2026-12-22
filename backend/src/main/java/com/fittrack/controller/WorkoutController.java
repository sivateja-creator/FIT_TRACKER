package com.fittrack.controller;

import com.fittrack.dto.WorkoutDtos.*;
import com.fittrack.service.WorkoutService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workouts")
public class WorkoutController {

    private final WorkoutService workoutService;

    public WorkoutController(WorkoutService workoutService) {
        this.workoutService = workoutService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<WorkoutPlanResponse> createWorkout(@Valid @RequestBody WorkoutPlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workoutService.createWorkout(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<WorkoutPlanResponse> updateWorkout(
            @PathVariable Long id,
            @Valid @RequestBody WorkoutPlanRequest request) {
        return ResponseEntity.ok(workoutService.updateWorkout(id, request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER','RECEPTIONIST')")
    public ResponseEntity<List<WorkoutPlanResponse>> getAllWorkouts() {
        return ResponseEntity.ok(workoutService.getAllWorkouts());
    }

    @GetMapping("/member/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER','RECEPTIONIST','MEMBER')")
    public ResponseEntity<List<WorkoutPlanResponse>> getMemberWorkouts(@PathVariable Long id) {
        return ResponseEntity.ok(workoutService.getMemberWorkouts(id));
    }

    @GetMapping("/trainer/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<List<WorkoutPlanResponse>> getTrainerWorkouts(@PathVariable Long id) {
        return ResponseEntity.ok(workoutService.getTrainerWorkouts(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<Map<String, String>> deleteWorkout(@PathVariable Long id) {
        workoutService.deleteWorkout(id);
        return ResponseEntity.ok(Map.of("message", "Workout plan deleted"));
    }
}
