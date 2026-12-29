package com.krishisetu.backend.dto;

import com.krishisetu.backend.entity.Role;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required.")
            @Size(min = 2, max = 120, message = "Full name must be 2 to 120 characters.")
            String fullName,

            @NotBlank(message = "Email is required.")
            @Email(message = "Please enter a valid email address.")
            @Size(max = 160)
            String email,

            @NotBlank(message = "Phone number is required.")
            @Pattern(regexp = "^[6-9]\\d{9}$", message = "Phone must be a valid 10-digit Indian mobile number.")
            String phone,

            @NotBlank(message = "Password is required.")
            @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters.")
            String password,

            @Size(max = 5)
            String languagePref,

            String village,
            String district,
            String state
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required.")
            @Email(message = "Please enter a valid email address.")
            String email,

            @NotBlank(message = "Password is required.")
            String password
    ) {}

    public record LanguageRequest(
            @NotBlank
            @Pattern(regexp = "^(en|hi)$", message = "Language must be 'en' or 'hi'.")
            String languagePref
    ) {}

    public record UserSummary(
            Long id,
            String fullName,
            String email,
            String phone,
            Role role,
            String languagePref,
            boolean active,
            LocalDateTime createdAt
    ) {}

    public record AuthResponse(
            String token,
            UserSummary user
    ) {}
}
