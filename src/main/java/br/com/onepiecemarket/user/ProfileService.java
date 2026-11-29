package br.com.onepiecemarket.user;

import br.com.onepiecemarket.user.ProfileDtos.ChangePasswordRequest;
import br.com.onepiecemarket.user.ProfileDtos.ProfileResponse;
import br.com.onepiecemarket.user.ProfileDtos.UpdateProfileRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    public ProfileService(UserRepository userRepository, PasswordEncoder passwordEncoder, JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(UUID userId) {
        return ProfileResponse.from(userRepository.findById(userId)
                .orElseThrow(ProfileNotFoundException::new));
    }

    @Transactional
    public ProfileResponse update(UUID userId, UpdateProfileRequest request) {
        User user = userRepository.findByIdForUpdate(userId).orElseThrow(ProfileNotFoundException::new);
        user.updateProfile(request.firstName().trim(), request.lastName().trim());
        return ProfileResponse.from(user);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userRepository.findByIdForUpdate(userId).orElseThrow(ProfileNotFoundException::new);
        if (request.currentPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new PasswordChangeException("Current password is incorrect");
        }
        if (request.newPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new PasswordChangeException("New password must not exceed 72 UTF-8 bytes");
        }
        user.updatePassword(passwordEncoder.encode(request.newPassword()));
        jdbcTemplate.update(
                "UPDATE onepiece_market.refresh_tokens SET revoked_at = ? "
                        + "WHERE user_id = ? AND revoked_at IS NULL",
                Instant.now(), userId);
    }

    public static class ProfileNotFoundException extends RuntimeException {
        public ProfileNotFoundException() { super("User profile not found"); }
    }

    public static class PasswordChangeException extends RuntimeException {
        public PasswordChangeException(String message) { super(message); }
    }
}
