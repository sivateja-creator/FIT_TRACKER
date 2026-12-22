package com.fittrack.dto;

import com.fittrack.entity.PaymentMethod;
import com.fittrack.entity.PaymentStatus;
import com.fittrack.entity.PaymentType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class PaymentDtos {

    public record RecordPaymentRequest(
            @NotNull(message = "Membership ID is required")
            Long membershipId,

            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
            BigDecimal amount,

            LocalDate paymentDate,

            @NotNull(message = "Payment method is required")
            PaymentMethod paymentMethod,

            String transactionReference,
            String notes
    ) {}

    public record RefundRequest(
            @NotNull(message = "Refund amount is required")
            @DecimalMin(value = "0.01", message = "Refund amount must be greater than zero")
            BigDecimal amount,

            PaymentMethod paymentMethod,
            String transactionReference,

            @NotBlank(message = "Refund reason is required")
            String reason
    ) {}

    public record PaymentResponse(
            Long id,
            Long memberId,
            String memberName,
            String memberEmail,
            Long membershipId,
            String planName,
            BigDecimal amount,
            LocalDate paymentDate,
            PaymentMethod paymentMethod,
            String transactionReference,
            PaymentStatus paymentStatus,
            PaymentType paymentType,
            Long relatedPaymentId,
            String receiptNumber,
            String notes,
            String recordedBy,
            BigDecimal membershipBalanceAfter
    ) {}

    public record MemberPaymentHistoryResponse(
            Long memberId,
            String memberName,
            BigDecimal totalPaid,
            BigDecimal totalRefunded,
            BigDecimal netPaid,
            BigDecimal pendingBalance,
            List<PaymentResponse> transactions
    ) {}
}
