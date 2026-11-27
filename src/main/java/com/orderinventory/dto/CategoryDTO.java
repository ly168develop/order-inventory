package com.orderinventory.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public final class CategoryDTO {
    public CategoryDTO() {
    }

    public record Response(Long id, String name) {}

    public record ResponseDetail(
            Long id,
            String name,
            String description
    ) {
    }


    public record Create(
            @NotBlank @Size(min = 6, max = 255) String name,
            @Size(max = 255) String description
    ) {
    }

    public record Update(
            @Size(min = 6, max = 255) String name,
            @Size(max = 255) String description
    ) {
    }
}
