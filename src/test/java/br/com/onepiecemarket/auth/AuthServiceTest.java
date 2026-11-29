package br.com.onepiecemarket.auth;

import br.com.onepiecemarket.auth.AuthDtos.LoginRequest;
import br.com.onepiecemarket.auth.AuthDtos.RegisterRequest;
import br.com.onepiecemarket.auth.AuthDtos.TokenResponse;
import br.com.onepiecemarket.user.Role;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static br.com.onepiecemarket.auth.AuthExceptions.EmailAlreadyRegisteredException;
import static br.com.onepiecemarket.auth.AuthExceptions.InvalidRefreshTokenException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                authenticationManager,
                passwordEncoder,
                jwtService,
                Duration.ofDays(30));
    }

    @Test
    void registersNormalizedEmailWithOnlyTheUserRole() {
        when(userRepository.existsByEmail("user@example.com")).thenReturn(false);
        when(passwordEncoder.encode("correct-horse-battery-staple")).thenReturn("bcrypt-hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = authService.register(new RegisterRequest(
                " User@Example.com ",
                "correct-horse-battery-staple",
                "  Monkey ",
                "D. Luffy "));

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(userCaptor.capture());
        assertThat(userCaptor.getValue().getEmail()).isEqualTo("user@example.com");
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("bcrypt-hash");
        assertThat(userCaptor.getValue().getRoles()).containsExactly(Role.USER);
        assertThat(result.firstName()).isEqualTo("Monkey");
    }

    @Test
    void refusesDuplicateEmail() {
        when(userRepository.existsByEmail("user@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest(
                "USER@example.com",
                "correct-horse-battery-staple",
                "Monkey",
                "D. Luffy")))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
    }

    @Test
    void loginIssuesAccessAndRefreshTokensForNewSession() {
        User user = new User("user@example.com", "bcrypt-hash", "Monkey", "D. Luffy");
        MarketplaceUserDetails principal = MarketplaceUserDetails.withoutSession(user);
        when(authenticationManager.authenticate(any()))
                .thenReturn(UsernamePasswordAuthenticationToken.authenticated(
                        principal, null, principal.getAuthorities()));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(jwtService.createAccessToken(eq(user), any(UUID.class))).thenReturn("signed-access-token");
        when(jwtService.getAccessTokenTtlSeconds()).thenReturn(900L);

        TokenResponse response = authService.login(
                new LoginRequest("USER@example.com", "correct-horse-battery-staple"));

        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        assertThat(response.accessToken()).isEqualTo("signed-access-token");
        assertThat(response.refreshToken()).hasSize(43);
        assertThat(response.expiresIn()).isEqualTo(900);
        assertThat(tokenCaptor.getValue().getSessionId()).isNotNull();
        assertThat(tokenCaptor.getValue().getUser()).isSameAs(user);
        assertThat(tokenCaptor.getValue().getExpiresAt())
                .isAfter(java.time.Instant.now().plus(Duration.ofDays(29)));
        assertThat(tokenCaptor.getValue().getTokenHash()).isNotEqualTo(response.refreshToken());
    }

    @Test
    void refreshRotatesTokenAndKeepsTheSession() {
        User user = new User("user@example.com", "bcrypt-hash", "Monkey", "D. Luffy");
        UUID sessionId = UUID.randomUUID();
        String oldRawToken = "previous-refresh-token";
        RefreshToken oldToken = new RefreshToken(
                sessionId, user, TokenHashing.sha256(oldRawToken), java.time.Instant.now().plusSeconds(3600));
        when(refreshTokenRepository.findByTokenHashForUpdate(TokenHashing.sha256(oldRawToken)))
                .thenReturn(Optional.of(oldToken));
        when(jwtService.createAccessToken(eq(user), eq(sessionId))).thenReturn("new-access-token");
        when(jwtService.getAccessTokenTtlSeconds()).thenReturn(900L);

        TokenResponse response = authService.refresh(oldRawToken);

        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        assertThat(oldToken.getRevokedAt()).isNotNull();
        assertThat(tokenCaptor.getValue().getSessionId()).isEqualTo(sessionId);
        assertThat(tokenCaptor.getValue().getTokenHash()).isNotEqualTo(oldToken.getTokenHash());
        assertThat(response.refreshToken()).isNotEqualTo(oldRawToken);
        assertThat(response.accessToken()).isEqualTo("new-access-token");
    }

    @Test
    void logoutRevokesTheWholeSession() {
        UUID sessionId = UUID.randomUUID();

        authService.logout(sessionId);

        verify(refreshTokenRepository).revokeSession(eq(sessionId), any(java.time.Instant.class));
    }

    @Test
    void replayingARevokedRefreshTokenRevokesItsSession() {
        User user = new User("user@example.com", "bcrypt-hash", "Monkey", "D. Luffy");
        UUID sessionId = UUID.randomUUID();
        String oldRawToken = "replayed-refresh-token";
        RefreshToken oldToken = new RefreshToken(
                sessionId, user, TokenHashing.sha256(oldRawToken), java.time.Instant.now().plusSeconds(3600));
        oldToken.revoke(java.time.Instant.now());
        when(refreshTokenRepository.findByTokenHashForUpdate(TokenHashing.sha256(oldRawToken)))
                .thenReturn(Optional.of(oldToken));

        assertThatThrownBy(() -> authService.refresh(oldRawToken))
                .isInstanceOf(InvalidRefreshTokenException.class);

        verify(refreshTokenRepository).revokeSession(eq(sessionId), any(java.time.Instant.class));
    }
}
