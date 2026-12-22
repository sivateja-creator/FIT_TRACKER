package com.fittrack.dto;

import com.fittrack.entity.MembershipPaymentStatus;
import com.fittrack.entity.MembershipStatus;
import com.fittrack.entity.PaymentMethod;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class MembershipDtos {

    public record PlanRequest(
            @NotBlank(message = "Plan name is required")
            String name,

            @NotNull(message = "Duration (days) is required")
            @Min(value = 1, message = "Duration must be at least 1 day")
            Integer durationDays,

            @NotNull(message = "Price is required")
            @DecimalMin(value = "1.0", message = "Price must be greater than zero")
            BigDecimal price,

            String description,
            Boolean active
    ) {}

    public record PlanResponse(
            Long id,
            String name,
            Integer durationDays,
            BigDecimal price,
            String description,
            Boolean active
    ) {}

    public record CreateMembershipRequest(
            @NotNull(message = "Member ID is required")
            Long memberId,

            @NotNull(message = "Plan ID is required")
            Long planId,

            LocalDate startDate,
            BigDecimal initialPayment,
            PaymentMethod paymentMethod,
            String transactionReference,
            String notes
    ) {}

    public record RenewMembershipRequest(
            @NotNull(message = "Plan ID is required")
            Long planId,

            LocalDate startDate,
            BigDecimal initialPayment,
            PaymentMethod paymentMethod,
            String transactionReference,
            String notes
    ) {}

    public record MembershipResponse(
            Long id,
            Long memberId,
            String memberName,
            String memberEmail,
            Long planId,
            String planName,
            Integer durationDays,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal planPrice,
            BigDecimal paidAmount,
            BigDecimal balanceAmount,
            MembershipStatus status,
            MembershipPaymentStatus paymentStatus,
            long daysRemaining,
            String notes
    ) {}
}
