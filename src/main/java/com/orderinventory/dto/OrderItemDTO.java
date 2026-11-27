package com.orderinventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public final class OrderItemDTO {
    private OrderItemDTO() {
    }

    public record Create(
            @NotNull @Positive Long productId,
            @NotNull @Positive Integer quantity
    ) {
    }

    public record Response(
            Long id,
            Long productId,
            String productName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal totalPrice
    ) {
    }
}
