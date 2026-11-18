package com.jmit.preplacement.dto;

import com.jmit.preplacement.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request and response shapes for login and password changes. */
public final class AuthDtos {
    private AuthDtos() { }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) { }

    /** mentorName is filled for students who have a mentor, and is null otherwise. */
    public record UserInfo(Long id, String name, String email, Role role, String batch, String mentorName,
                           boolean consentNeeded, boolean passwordChangeNeeded,
                           String department) { }

    public record ForgotRequest(@NotBlank @Email String email) { }

    public record ResetRequest(@NotBlank String token,
            @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String newPassword) { }

    public record PasswordConfirm(@NotBlank String password) { }

    /** Shown once after a password is reset by a mentor or the HOD. */
    public record TempCredentials(String email, String temporaryPassword) { }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String newPassword) { }

    public record AuthResponse(String token, UserInfo user) { }
}
