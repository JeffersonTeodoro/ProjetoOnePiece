package br.com.onepiecemarket.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AuthRateLimitCleanup {

    private final JdbcTemplate jdbcTemplate;

    public AuthRateLimitCleanup(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Scheduled(cron = "0 17 * * * *")
    public void deleteExpiredBuckets() {
        jdbcTemplate.update(
                "DELETE FROM onepiece_market.auth_rate_limits "
                        + "WHERE updated_at < CURRENT_TIMESTAMP - INTERVAL '1 day'");
        jdbcTemplate.update(
                "DELETE FROM onepiece_market.mercadopago_oauth_states "
                        + "WHERE expires_at < CURRENT_TIMESTAMP - INTERVAL '1 day'");
    }
}
