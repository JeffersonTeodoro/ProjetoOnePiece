package br.com.onepiecemarket.auth;

import br.com.onepiecemarket.user.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("one-piece-market-test-secret-32b".getBytes());

    private final JwtService jwtService = new JwtService(SECRET, Duration.ofMinutes(15));

    @Test
    void createsSignedTokenWithUserAndSessionClaims() {
        User user = new User("user@example.com", "password-hash", "Monkey", "D. Luffy");
        UUID sessionId = UUID.randomUUID();

        JwtService.TokenClaims claims =
                jwtService.parseAccessToken(jwtService.createAccessToken(user, sessionId));

        assertThat(claims.userId()).isEqualTo(user.getId());
        assertThat(claims.sessionId()).isEqualTo(sessionId);
        assertThat(jwtService.getAccessTokenTtlSeconds()).isEqualTo(900);
    }

    @Test
    void rejectsMalformedOrTamperedTokens() {
        assertThatThrownBy(() -> jwtService.parseAccessToken("not.a.jwt"))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsSigningKeysShorterThan256Bits() {
        String shortSecret = Base64.getEncoder().encodeToString("short".getBytes());

        assertThatThrownBy(() -> new JwtService(shortSecret, Duration.ofMinutes(15)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("256 bits");
    }
}
