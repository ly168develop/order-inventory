package com.orderinventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class OrderDTO {
    private OrderDTO() {
    }

    public record Response(
            Long id,
            String orderCode,
            Long customerId,
            String status,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal shippingFee,
            BigDecimal totalAmount,
            String paymentMethod,
            String paymentStatus,
            String shippingAddress,
            String note,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            List<OrderItemDTO.Response> productList
    ) {
    }

    public record Create(
            @NotBlank @Size(max = 50) String orderCode,
            @Positive Long customerId,
            @NotBlank @Pattern(regexp = "PENDING") String status,
            @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal discountAmount,
            @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal shippingFee,
            @Pattern(regexp = "COD|BANK_TRANSFER|CREDIT_CARD|E_WALLET") String paymentMethod,
            @Pattern(regexp = "PENDING") String paymentStatus,
            String shippingAddress,
            String note,
            @NotEmpty @Valid List<OrderItemDTO.Create> productList
    ) {
    }

    public record Update(
            @Size(max = 50) String orderCode,
            @Positive Long customerId,
            @Size(max = 30) String status,
            @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal discountAmount,
            @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal shippingFee,
            @Pattern(regexp = "COD|BANK_TRANSFER|CREDIT_CARD|E_WALLET") String paymentMethod,
            @Pattern(regexp = "PENDING|PAID|FAILED|REFUNDED|CANCELLED") String paymentStatus,
            String shippingAddress,
            String note,
            @Size(min = 1) @Valid List<OrderItemDTO.Create> productList
    ) {
    }
}
