package br.com.onepiecemarket.auth;

import br.com.onepiecemarket.auth.AuthDtos.LoginRequest;
import br.com.onepiecemarket.auth.AuthDtos.RegisterRequest;
import br.com.onepiecemarket.auth.AuthDtos.TokenResponse;
import br.com.onepiecemarket.auth.AuthDtos.UserResponse;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.user.UserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static br.com.onepiecemarket.auth.AuthExceptions.EmailAlreadyRegisteredException;
import static br.com.onepiecemarket.auth.AuthExceptions.InvalidPasswordException;
import static br.com.onepiecemarket.auth.AuthExceptions.InvalidRefreshTokenException;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Duration refreshTokenTtl;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            AuthenticationManager authenticationManager,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${marketplace.security.jwt.refresh-token-ttl}") Duration refreshTokenTtl) {
        if (refreshTokenTtl.isNegative() || refreshTokenTtl.isZero()) {
            throw new IllegalArgumentException("JWT refresh-token TTL must be positive");
        }
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.authenticationManager = authenticationManager;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        validatePasswordLength(request.password());
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        User user = new User(
                email,
                passwordEncoder.encode(request.password()),
                request.firstName().trim(),
                request.lastName().trim());
        try {
            return UserResponse.from(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            if (isEmailUniqueConstraint(exception)) {
                throw new EmailAlreadyRegisteredException();
            }
            throw exception;
        }
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        validatePasswordLength(request.password());
        String email = normalizeEmail(request.email());
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
        MarketplaceUserDetails principal = (MarketplaceUserDetails) authentication.getPrincipal();
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new IllegalStateException("Authenticated user no longer exists"));
        UUID sessionId = UUID.randomUUID();
        return issueTokenPair(user, sessionId);
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public TokenResponse refresh(String rawRefreshToken) {
        Instant now = Instant.now();
        RefreshToken oldToken = refreshTokenRepository
                .findByTokenHashForUpdate(TokenHashing.sha256(rawRefreshToken))
                .orElseThrow(InvalidRefreshTokenException::new);

        if (oldToken.getRevokedAt() != null) {
            refreshTokenRepository.revokeSession(oldToken.getSessionId(), now);
            throw new InvalidRefreshTokenException();
        }
        if (!oldToken.getExpiresAt().isAfter(now)) {
            throw new InvalidRefreshTokenException();
        }

        User user = oldToken.getUser();
        if (!user.isEnabled()) {
            refreshTokenRepository.revokeSession(oldToken.getSessionId(), now);
            oldToken.revoke(now);
            throw new InvalidRefreshTokenException();
        }

        oldToken.revoke(now);
        return issueTokenPair(user, oldToken.getSessionId());
    }

    @Transactional
    public void logout(UUID sessionId) {
        refreshTokenRepository.revokeSession(sessionId, Instant.now());
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(UUID userId) {
        return userRepository.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new IllegalStateException("Authenticated user no longer exists"));
    }

    private TokenResponse issueTokenPair(User user, UUID sessionId) {
        String rawRefreshToken = generateRefreshToken();
        Instant expiresAt = Instant.now().plus(refreshTokenTtl);
        refreshTokenRepository.save(new RefreshToken(
                sessionId,
                user,
                TokenHashing.sha256(rawRefreshToken),
                expiresAt));
        return new TokenResponse(
                "Bearer",
                jwtService.createAccessToken(user, sessionId),
                rawRefreshToken,
                jwtService.getAccessTokenTtlSeconds(),
                UserResponse.from(user));
    }

    private String generateRefreshToken() {
        byte[] random = new byte[32];
        SECURE_RANDOM.nextBytes(random);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private static void validatePasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidPasswordException();
        }
    }

    private static boolean isEmailUniqueConstraint(DataIntegrityViolationException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation
                    && "uk_users_email".equals(violation.getConstraintName())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
