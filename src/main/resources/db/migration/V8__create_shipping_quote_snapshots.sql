CREATE TABLE onepiece_market.shipping_quote_snapshots
(
    id              UUID PRIMARY KEY,
    seller_order_id UUID NOT NULL UNIQUE REFERENCES onepiece_market.seller_orders (id),
    provider        VARCHAR(60) NOT NULL,
    service_code    VARCHAR(120) NOT NULL,
    service_name    VARCHAR(200) NOT NULL,
    amount          NUMERIC(12, 2) NOT NULL,
    currency        CHAR(3) NOT NULL,
    expires_at      TIMESTAMPTZ NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_shipping_quote_amount CHECK (amount >= 0)
);
