package com.fittrack.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public class WorkoutDtos {

    public record ExerciseDto(
            Long id,

            @NotBlank(message = "Exercise name is required")
            String exerciseName,

            @NotNull(message = "Sets are required")
            @Min(value = 1, message = "Sets must be at least 1")
            Integer sets,

            @NotNull(message = "Repetitions are required")
            @Min(value = 1, message = "Repetitions must be at least 1")
            Integer repetitions,

            @Min(value = 0, message = "Rest time cannot be negative")
            Integer restSeconds,

            String notes
    ) {}

    public record WorkoutPlanRequest(
            @NotNull(message = "Member ID is required")
            Long memberId,

            @NotNull(message = "Trainer ID is required")
            Long trainerId,

            @NotBlank(message = "Workout name is required")
            String workoutName,

            LocalDate workoutDate,
            String instructions,
            String status,

            @NotEmpty(message = "At least one exercise is required")
            @Valid
            List<ExerciseDto> exercises
    ) {}

    public record WorkoutPlanResponse(
            Long id,
            Long memberId,
            String memberName,
            Long trainerId,
            String trainerName,
            String workoutName,
            LocalDate workoutDate,
            String instructions,
            String status,
            List<ExerciseDto> exercises
    ) {}
}
