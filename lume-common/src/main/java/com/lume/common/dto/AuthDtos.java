package com.lume.common.dto;

import com.lume.common.enums.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank(message = "Kullanıcı adı veya e-posta zorunludur") String usernameOrEmail,
            @NotBlank(message = "Şifre zorunludur") String password
    ) {}

    public record RegisterRequest(
            @NotBlank(message = "Ad zorunludur") String firstName,
            @NotBlank(message = "Soyad zorunludur") String lastName,
            @NotBlank(message = "E-posta zorunludur") @Email(message = "Geçerli bir e-posta giriniz") String email,
            @NotBlank(message = "Telefon zorunludur") String phone,
            @NotBlank(message = "Kullanıcı adı zorunludur") @Size(min = 3, max = 50) String username,
            @NotBlank(message = "Şifre zorunludur") @Size(min = 6, max = 100) String password,
            @NotBlank(message = "Şifre tekrarı zorunludur") String confirmPassword,
            LocalDate birthDate
    ) {}

    public record AuthResponse(
            String token,
            Long userId,
            Long customerId,
            Long employeeId,
            String username,
            String fullName,
            String email,
            String phone,
            RoleName role,
            boolean demoMode,
            LocalDateTime expiresAt
    ) {}

    public record PasswordResetRequestDto(
            @NotBlank(message = "E-posta veya kullanıcı adı zorunludur") String emailOrUsername
    ) {}

    public record PasswordResetTokenResponse(
            String message,
            boolean demoMode,
            String demoToken,
            LocalDateTime expiresAt
    ) {}

    public record PasswordResetConfirmDto(
            @NotBlank String token,
            @NotBlank @Size(min = 6) String newPassword,
            @NotBlank String confirmPassword
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 6) String newPassword,
            @NotBlank String confirmPassword
    ) {}

    public record UpdateProfileRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            @Email @NotBlank String email,
            String phone,
            LocalDate birthDate,
            String dietaryPreferences
    ) {}

    public record UserProfileDto(
            Long userId,
            Long customerId,
            Long employeeId,
            String username,
            String firstName,
            String lastName,
            String email,
            String phone,
            RoleName role,
            LocalDate birthDate,
            String dietaryPreferences
    ) {}
}
