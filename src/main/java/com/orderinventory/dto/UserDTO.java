package com.orderinventory.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public final class UserDTO {
    public UserDTO() {
    }

    public record Response(
            Long id,
            String fullName,
            String email,
            String phone,
            String role,
            String status,
            String address,
            OffsetDateTime lastLoginAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ){}

    public record Create(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 128) String password,
            @Size(max = 20) String phone,
            String address
    ) {}

    public record Update(
            @Size(min = 1, max = 150) String fullName,
            @Email @Size(max = 255) String email,
            @Size(max = 20) String phone,
            String address
    ) {}

    public record Login(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 255) String password
    ) {}

    public record LoginResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresIn,
            Response user
    ) {}

    public record Refresh(
            @NotBlank @Size(max = 256) String refreshToken
    ) {}
}
