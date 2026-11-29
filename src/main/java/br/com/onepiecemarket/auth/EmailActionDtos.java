package br.com.onepiecemarket.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class EmailActionDtos {
    private EmailActionDtos() {
    }

    public record EmailRequest(@NotBlank @Email @Size(max = 320) String email) {
    }

    public record TokenRequest(@NotBlank @Size(max = 200) String token) {
    }

    public record ResetPasswordRequest(
            @NotBlank @Size(max = 200) String token,
            @NotBlank @Size(min = 12, max = 72) String newPassword) {
    }
}
