package com.fittrack.dto;

import com.fittrack.entity.EntityStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class TrainerDtos {

    public record TrainerRequest(
            @NotBlank(message = "Trainer name is required")
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Valid email is required")
            String email,

            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^[0-9+\\-\\s]{10,15}$", message = "Mobile number must be 10-15 digits")
            String phone,

            @NotBlank(message = "Specialization is required")
            String specialization,

            @Min(value = 0, message = "Experience cannot be negative")
            Integer experienceYears,

            @DecimalMin(value = "0.0", message = "Salary cannot be negative")
            BigDecimal salary,

            LocalDate joiningDate,
            String availability,
            EntityStatus status
    ) {}

    public record TrainerResponse(
            Long id,
            String name,
            String email,
            String phone,
            String specialization,
            Integer experienceYears,
            BigDecimal salary,
            LocalDate joiningDate,
            String availability,
            EntityStatus status,
            long activeMemberCount
    ) {}

    public record AssignmentRequest(
            @NotNull(message = "Member ID is required")
            Long memberId,

            @NotNull(message = "Trainer ID is required")
            Long trainerId,

            LocalDate startDate,
            LocalDate endDate,
            String notes
    ) {}

    public record AssignmentResponse(
            Long id,
            Long memberId,
            String memberName,
            String memberEmail,
            Long trainerId,
            String trainerName,
            String specialization,
            LocalDate startDate,
            LocalDate endDate,
            String status,
            String notes
    ) {}

    public record ReassignRequest(
            @NotNull(message = "Target trainer ID is required")
            Long newTrainerId,
            String notes
    ) {}
}
