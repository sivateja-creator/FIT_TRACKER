package com.fittrack.dto;

import com.fittrack.entity.EntityStatus;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public class MemberDtos {

    public record MemberRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 120, message = "Name must be at most 120 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Valid email address is required")
            String email,

            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^[0-9+\\-\\s]{10,15}$", message = "Mobile number must be 10-15 digits")
            String phone,

            String gender,
            LocalDate dateOfBirth,
            String address,
            LocalDate joiningDate,

            @Positive(message = "Height must be positive")
            Double height,

            @Positive(message = "Weight must be positive")
            Double weight,

            String emergencyContact,
            EntityStatus status
    ) {}

    public record MemberResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            String gender,
            LocalDate dateOfBirth,
            String address,
            LocalDate joiningDate,
            Double height,
            Double weight,
            Double bmi,
            String emergencyContact,
            EntityStatus status,
            String activePlanName,
            LocalDate activePlanExpiry,
            String membershipStatus,
            String assignedTrainerName,
            Long assignedTrainerId
    ) {}
}
