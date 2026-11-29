CREATE TABLE onepiece_market.auth_rate_limits
(
    bucket_hash   CHAR(64) PRIMARY KEY,
    window_start  TIMESTAMPTZ NOT NULL,
    request_count INTEGER NOT NULL,
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_auth_rate_limit_count CHECK (request_count > 0)
);

CREATE INDEX idx_auth_rate_limits_updated
    ON onepiece_market.auth_rate_limits (updated_at);
