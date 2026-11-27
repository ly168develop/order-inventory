package com.orderinventory.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public final class ProductDTO {
    public ProductDTO() {
    }

    public record Response(
            Long id,
            String name,
            BigDecimal price,
            Integer quantity,
            String description,
            Boolean isActive,
            String thumbnail,
            CategoryDTO.Response category,
            OffsetDateTime createAt,
            OffsetDateTime editAt
    ) {
    }


    public record Create(
            @NotBlank() @Size(min = 6, max = 255) String name,
            @NotNull() @DecimalMin(value = "0.0") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @NotNull() @Min(value = 0) Integer quantity,
            @Size(max = 255) String description,
            Boolean isActive,
            @NotNull() Long categoryId
    ) {
    }

    public record Update(
            @Size(min = 6, max = 255) String name,
            @DecimalMin("0.0") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @Min(0) Integer quantity,
            @Size(max = 255) String description,
            Boolean isActive,
            Boolean clearDescription,
            Long categoryId
    ) {
    }
}
