package br.com.onepiecemarket.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public class MarketplaceSettingsRepository {

    private final JdbcTemplate jdbcTemplate;

    public MarketplaceSettingsRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public BigDecimal getDefaultCommissionPercent() {
        String value = jdbcTemplate.queryForObject(
                "SELECT setting_value #>> '{}' FROM onepiece_market.marketplace_settings "
                        + "WHERE setting_key = 'default_commission_percent'",
                String.class);
        return new BigDecimal(value);
    }

    public void setDefaultCommissionPercent(BigDecimal percent) {
        int updated = jdbcTemplate.update(
                "UPDATE onepiece_market.marketplace_settings "
                        + "SET setting_value = to_jsonb(?::numeric), updated_at = CURRENT_TIMESTAMP "
                        + "WHERE setting_key = 'default_commission_percent'",
                percent);
        if (updated != 1) {
            throw new IllegalStateException("Default commission setting is missing");
        }
    }
}
