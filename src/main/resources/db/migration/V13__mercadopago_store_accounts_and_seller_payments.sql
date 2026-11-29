ALTER TABLE onepiece_market.payments
    ADD COLUMN seller_order_id UUID REFERENCES onepiece_market.seller_orders (id),
    ADD COLUMN provider_checkout_id VARCHAR(200);

DROP INDEX onepiece_market.uk_payment_order;

CREATE INDEX idx_payment_seller_order
    ON onepiece_market.payments (seller_order_id)
    WHERE seller_order_id IS NOT NULL;

CREATE TABLE onepiece_market.mercadopago_store_accounts
(
    store_id               UUID PRIMARY KEY REFERENCES onepiece_market.stores (id),
    provider_user_id       VARCHAR(100) NOT NULL UNIQUE,
    access_token_encrypted TEXT NOT NULL,
    refresh_token_encrypted TEXT NOT NULL,
    expires_at             TIMESTAMPTZ NOT NULL,
    scope                  VARCHAR(1000),
    connected_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE onepiece_market.mercadopago_oauth_states
(
    id          UUID PRIMARY KEY,
    store_id    UUID NOT NULL REFERENCES onepiece_market.stores (id),
    user_id     UUID NOT NULL REFERENCES onepiece_market.users (id),
    state_hash  CHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_mp_oauth_states_expiry
    ON onepiece_market.mercadopago_oauth_states (expires_at)
    WHERE consumed_at IS NULL;
