package br.com.onepiecemarket.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;

@Component
public class AuthenticationRateLimitFilter extends OncePerRequestFilter {

    private static final Map<String, Integer> LIMITS = Map.of(
            "/api/v1/auth/login", 30,
            "/api/v1/auth/register", 5,
            "/api/v1/auth/refresh", 30,
            "/api/v1/auth/forgot-password", 5,
            "/api/v1/auth/reset-password", 5);

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public AuthenticationRateLimitFilter(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !LIMITS.containsKey(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        int limit = LIMITS.get(request.getRequestURI());
        String identity = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
        int count = jdbcTemplate.queryForObject(
                """
                        INSERT INTO onepiece_market.auth_rate_limits AS current_limit
                            (bucket_hash, window_start, request_count, updated_at)
                        VALUES (?, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP)
                        ON CONFLICT (bucket_hash) DO UPDATE SET
                            window_start = CASE
                                WHEN current_limit.window_start
                                     <= CURRENT_TIMESTAMP - INTERVAL '1 minute'
                                THEN CURRENT_TIMESTAMP
                                ELSE current_limit.window_start
                            END,
                            request_count = CASE
                                WHEN current_limit.window_start
                                     <= CURRENT_TIMESTAMP - INTERVAL '1 minute'
                                THEN 1
                                ELSE current_limit.request_count + 1
                            END,
                            updated_at = CURRENT_TIMESTAMP
                        RETURNING request_count
                        """,
                Integer.class,
                hash(request.getRequestURI() + ":" + identity));
        if (count > limit) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", "60");
            response.setContentType("application/json");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            objectMapper.writeValue(response.getOutputStream(),
                    Map.of("status", 429, "error", "Too Many Requests",
                            "message", "Authentication request limit exceeded"));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
