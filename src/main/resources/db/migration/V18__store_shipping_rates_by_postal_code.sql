CREATE TABLE onepiece_market.store_shipping_rates
(
    id                      UUID PRIMARY KEY,
    store_id                UUID NOT NULL REFERENCES onepiece_market.stores (id),
    label                   VARCHAR(120) NOT NULL,
    postal_code_start       VARCHAR(8) NOT NULL,
    postal_code_end         VARCHAR(8) NOT NULL,
    amount                  NUMERIC(12, 2) NOT NULL,
    estimated_delivery_days INTEGER,
    active                  BOOLEAN NOT NULL DEFAULT TRUE,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_store_shipping_rate_postal_codes CHECK (
        postal_code_start ~ '^[0-9]{8}$'
        AND postal_code_end ~ '^[0-9]{8}$'
        AND postal_code_start <= postal_code_end),
    CONSTRAINT ck_store_shipping_rate_amount CHECK (amount >= 0),
    CONSTRAINT ck_store_shipping_rate_delivery_days CHECK (
        estimated_delivery_days IS NULL OR estimated_delivery_days >= 0)
);

CREATE INDEX idx_store_shipping_rates_lookup
    ON onepiece_market.store_shipping_rates (store_id, active, postal_code_start, postal_code_end);
