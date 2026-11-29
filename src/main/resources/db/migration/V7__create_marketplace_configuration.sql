CREATE TABLE onepiece_market.marketplace_settings
(
    setting_key   VARCHAR(120) PRIMARY KEY,
    setting_value JSONB NOT NULL,
    updated_by    UUID REFERENCES onepiece_market.users (id),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO onepiece_market.marketplace_settings (setting_key, setting_value)
VALUES ('default_commission_percent', '0'::JSONB);
