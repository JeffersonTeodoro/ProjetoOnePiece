package br.com.onepiecemarket.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class ProfileDtos {
    private ProfileDtos() {
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName) {
    }

    public record ChangePasswordRequest(
            @NotBlank @Size(max = 72) String currentPassword,
            @NotBlank @Size(min = 12, max = 72) String newPassword) {
    }

    public record ProfileResponse(
            java.util.UUID id,
            String email,
            String firstName,
            String lastName,
            java.util.Set<Role> roles,
            boolean emailVerified) {
        static ProfileResponse from(User user) {
            return new ProfileResponse(
                    user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                    user.getRoles(), user.isEmailVerified());
        }
    }
}
