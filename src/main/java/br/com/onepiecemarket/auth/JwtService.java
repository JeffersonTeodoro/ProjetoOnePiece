package br.com.onepiecemarket.auth;

import br.com.onepiecemarket.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final Duration accessTokenTtl;

    public JwtService(
            @Value("${marketplace.security.jwt.secret-base64}") String secretBase64,
            @Value("${marketplace.security.jwt.access-token-ttl}") Duration accessTokenTtl) {
        byte[] secret = Decoders.BASE64.decode(secretBase64);
        if (secret.length < 32) {
            throw new IllegalArgumentException("JWT signing key must contain at least 256 bits");
        }
        if (accessTokenTtl.isNegative() || accessTokenTtl.isZero()) {
            throw new IllegalArgumentException("JWT access-token TTL must be positive");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret);
        this.accessTokenTtl = accessTokenTtl;
    }

    public String createAccessToken(User user, UUID sessionId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("sid", sessionId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(signingKey)
                .compact();
    }

    public TokenClaims parseAccessToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return new TokenClaims(
                UUID.fromString(claims.getSubject()),
                UUID.fromString(claims.get("sid", String.class)));
    }

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtl.toSeconds();
    }

    public record TokenClaims(UUID userId, UUID sessionId) {
    }
}
