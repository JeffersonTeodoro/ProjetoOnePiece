package br.com.onepiecemarket.auth;

import br.com.onepiecemarket.auth.EmailActionDtos.EmailRequest;
import br.com.onepiecemarket.auth.EmailActionDtos.ResetPasswordRequest;
import br.com.onepiecemarket.notification.EmailNotificationProvider;
import br.com.onepiecemarket.notification.Notification;
import br.com.onepiecemarket.notification.NotificationRepository;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.security.SecureRandom;

import static br.com.onepiecemarket.auth.EmailActionToken.Action.*;

@Service
public class EmailActionService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final EmailActionTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final List<EmailNotificationProvider> emailProviders;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;
    private final String publicBaseUrl;

    public EmailActionService(
            EmailActionTokenRepository tokenRepository,
            UserRepository userRepository,
            NotificationRepository notificationRepository,
            List<EmailNotificationProvider> emailProviders,
            PasswordEncoder passwordEncoder,
            JdbcTemplate jdbcTemplate,
            @Value("${marketplace.notifications.public-base-url:}") String publicBaseUrl) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.emailProviders = emailProviders;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
        this.publicBaseUrl = publicBaseUrl;
    }

    @Transactional
    public void requestPasswordReset(EmailRequest request) {
        ensureEmailDeliveryConfigured();
        userRepository.findByEmail(normalizeEmail(request.email()))
                .ifPresent(user -> createActionToken(user, RESET_PASSWORD));
    }

    @Transactional
    public void requestEmailVerification(UUID userId) {
        ensureEmailDeliveryConfigured();
        User user = userRepository.findByIdForUpdate(userId).orElseThrow(InvalidEmailActionTokenException::new);
        if (!user.isEmailVerified()) {
            createActionToken(user, VERIFY_EMAIL);
        }
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidEmailActionTokenException("Password exceeds BCrypt's 72-byte limit");
        }
        EmailActionToken token = getUsableToken(request.token(), RESET_PASSWORD);
        User user = token.getUser();
        user.updatePassword(passwordEncoder.encode(request.newPassword()));
        token.markUsed();
        jdbcTemplate.update(
                "UPDATE onepiece_market.refresh_tokens SET revoked_at = CURRENT_TIMESTAMP "
                        + "WHERE user_id = ? AND revoked_at IS NULL",
                user.getId());
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        EmailActionToken token = getUsableToken(rawToken, VERIFY_EMAIL);
        token.getUser().markEmailVerified();
        token.markUsed();
    }

    private void createActionToken(User user, EmailActionToken.Action action) {
        tokenRepository.invalidateUnused(user.getId(), action);
        byte[] randomToken = new byte[32];
        SECURE_RANDOM.nextBytes(randomToken);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomToken);
        tokenRepository.save(new EmailActionToken(
                user, hash(rawToken), action, Instant.now().plus(30, ChronoUnit.MINUTES)));
        String path = action == RESET_PASSWORD ? "/reset-password" : "/verify-email";
        notificationRepository.save(new Notification(
                user,
                action.name(),
                Map.of("actionUrl", publicBaseUrl + path + "?token=" + rawToken)));
    }

    private EmailActionToken getUsableToken(String rawToken, EmailActionToken.Action action) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidEmailActionTokenException();
        }
        EmailActionToken token = tokenRepository.findByHashForUpdate(hash(rawToken))
                .filter(candidate -> candidate.getAction() == action
                        && candidate.getUsedAt() == null
                        && candidate.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(InvalidEmailActionTokenException::new);
        return token;
    }

    private void ensureEmailDeliveryConfigured() {
        if (emailProviders.stream().noneMatch(EmailNotificationProvider::isConfigured)
                || publicBaseUrl.isBlank()
                || !(publicBaseUrl.startsWith("https://")
                || publicBaseUrl.startsWith("http://localhost")
                || publicBaseUrl.startsWith("http://127.0.0.1"))) {
            throw new EmailDeliveryUnavailableException();
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    public static class InvalidEmailActionTokenException extends RuntimeException {
        public InvalidEmailActionTokenException() { super("Email action token is invalid or expired"); }
        public InvalidEmailActionTokenException(String message) { super(message); }
    }

    public static class EmailDeliveryUnavailableException extends RuntimeException {
        public EmailDeliveryUnavailableException() {
            super("Email delivery is not configured");
        }
    }
}
