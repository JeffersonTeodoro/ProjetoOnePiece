CREATE TABLE onepiece_market.carts
(
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL UNIQUE REFERENCES onepiece_market.users (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE onepiece_market.cart_items
(
    id         UUID PRIMARY KEY,
    cart_id    UUID NOT NULL REFERENCES onepiece_market.carts (id) ON DELETE CASCADE,
    listing_id UUID NOT NULL REFERENCES onepiece_market.listings (id),
    quantity   INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_cart_item_quantity CHECK (quantity > 0),
    CONSTRAINT uk_cart_listing UNIQUE (cart_id, listing_id)
);

CREATE TABLE onepiece_market.orders
(
    id                  UUID PRIMARY KEY,
    buyer_id            UUID NOT NULL REFERENCES onepiece_market.users (id),
    shipping_address_id UUID NOT NULL REFERENCES onepiece_market.addresses (id),
    shipping_address_snapshot JSONB NOT NULL,
    status              VARCHAR(24) NOT NULL,
    currency            CHAR(3) NOT NULL DEFAULT 'BRL',
    items_subtotal      NUMERIC(14, 2) NOT NULL,
    shipping_total      NUMERIC(14, 2) NOT NULL DEFAULT 0,
    grand_total         NUMERIC(14, 2) NOT NULL,
    idempotency_key     VARCHAR(160) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_orders_buyer_idempotency UNIQUE (buyer_id, idempotency_key),
    CONSTRAINT ck_orders_status CHECK (
        status IN ('PENDING_PAYMENT', 'PAID', 'PROCESSING', 'SHIPPED', 'COMPLETED', 'CANCELLED', 'REFUNDED')),
    CONSTRAINT ck_orders_totals CHECK (
        items_subtotal >= 0 AND shipping_total >= 0 AND grand_total = items_subtotal + shipping_total)
);

CREATE INDEX idx_orders_buyer_created ON onepiece_market.orders (buyer_id, created_at DESC);

CREATE TABLE onepiece_market.seller_orders
(
    id                 UUID PRIMARY KEY,
    order_id           UUID NOT NULL REFERENCES onepiece_market.orders (id),
    store_id           UUID NOT NULL REFERENCES onepiece_market.stores (id),
    status             VARCHAR(24) NOT NULL,
    currency           CHAR(3) NOT NULL DEFAULT 'BRL',
    items_subtotal     NUMERIC(14, 2) NOT NULL,
    shipping_amount    NUMERIC(14, 2) NOT NULL DEFAULT 0,
    commission_amount  NUMERIC(14, 2) NOT NULL DEFAULT 0,
    seller_amount      NUMERIC(14, 2) NOT NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_seller_orders_status CHECK (
        status IN ('PENDING_PAYMENT', 'PAID', 'PROCESSING', 'SHIPPED', 'COMPLETED', 'CANCELLED', 'REFUNDED')),
    CONSTRAINT ck_seller_orders_amounts CHECK (
        items_subtotal >= 0 AND shipping_amount >= 0 AND commission_amount >= 0
        AND seller_amount = items_subtotal + shipping_amount - commission_amount)
);

CREATE INDEX idx_seller_orders_store_created ON onepiece_market.seller_orders (store_id, created_at DESC);
CREATE INDEX idx_seller_orders_order ON onepiece_market.seller_orders (order_id);

CREATE TABLE onepiece_market.inventory_reservations
(
    id              UUID PRIMARY KEY,
    listing_id      UUID NOT NULL REFERENCES onepiece_market.listings (id),
    order_id        UUID NOT NULL REFERENCES onepiece_market.orders (id),
    quantity        INTEGER NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    expires_at      TIMESTAMPTZ NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_inventory_reservation_quantity CHECK (quantity > 0),
    CONSTRAINT ck_inventory_reservation_status CHECK (status IN ('ACTIVE', 'COMMITTED', 'RELEASED', 'EXPIRED'))
);

CREATE INDEX idx_inventory_reservations_expiry ON onepiece_market.inventory_reservations (status, expires_at);

CREATE TABLE onepiece_market.order_items
(
    id              UUID PRIMARY KEY,
    seller_order_id UUID NOT NULL REFERENCES onepiece_market.seller_orders (id),
    listing_id      UUID NOT NULL REFERENCES onepiece_market.listings (id),
    printing_id     UUID NOT NULL REFERENCES onepiece_market.card_printings (id),
    title_snapshot  VARCHAR(240) NOT NULL,
    condition       VARCHAR(24) NOT NULL,
    language        VARCHAR(16) NOT NULL,
    variant         VARCHAR(100) NOT NULL,
    unit_price      NUMERIC(12, 2) NOT NULL,
    quantity        INTEGER NOT NULL,
    line_total      NUMERIC(14, 2) NOT NULL,
    CONSTRAINT ck_order_items_amount CHECK (
        unit_price > 0 AND quantity > 0 AND line_total = unit_price * quantity)
);

CREATE TABLE onepiece_market.order_status_history
(
    id         UUID PRIMARY KEY,
    order_id   UUID REFERENCES onepiece_market.orders (id),
    seller_order_id UUID REFERENCES onepiece_market.seller_orders (id),
    old_status VARCHAR(24),
    new_status VARCHAR(24) NOT NULL,
    changed_by UUID REFERENCES onepiece_market.users (id),
    details    JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_order_history_parent CHECK (order_id IS NOT NULL OR seller_order_id IS NOT NULL)
);

CREATE TABLE onepiece_market.payments
(
    id                UUID PRIMARY KEY,
    order_id          UUID NOT NULL REFERENCES onepiece_market.orders (id),
    provider          VARCHAR(60) NOT NULL,
    provider_payment_id VARCHAR(200),
    status            VARCHAR(24) NOT NULL,
    amount            NUMERIC(14, 2) NOT NULL,
    currency          CHAR(3) NOT NULL DEFAULT 'BRL',
    idempotency_key   VARCHAR(160) NOT NULL UNIQUE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_payments_status CHECK (
        status IN ('PENDING', 'AUTHORIZED', 'PAID', 'FAILED', 'CANCELLED', 'REFUNDED', 'PARTIALLY_REFUNDED')),
    CONSTRAINT ck_payments_amount CHECK (amount > 0),
    CONSTRAINT uk_payment_provider_id UNIQUE (provider, provider_payment_id)
);

CREATE TABLE onepiece_market.payment_splits
(
    id                UUID PRIMARY KEY,
    payment_id        UUID NOT NULL REFERENCES onepiece_market.payments (id),
    seller_order_id   UUID NOT NULL REFERENCES onepiece_market.seller_orders (id),
    provider_split_id VARCHAR(200),
    gross_amount      NUMERIC(14, 2) NOT NULL,
    commission_amount NUMERIC(14, 2) NOT NULL,
    net_amount        NUMERIC(14, 2) NOT NULL,
    currency          CHAR(3) NOT NULL DEFAULT 'BRL',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_payment_splits_amounts CHECK (
        gross_amount >= 0 AND commission_amount >= 0 AND net_amount = gross_amount - commission_amount)
);

CREATE TABLE onepiece_market.payouts
(
    id                   UUID PRIMARY KEY,
    seller_order_id      UUID NOT NULL REFERENCES onepiece_market.seller_orders (id),
    provider             VARCHAR(60) NOT NULL,
    provider_payout_id   VARCHAR(200),
    status               VARCHAR(24) NOT NULL,
    amount               NUMERIC(14, 2) NOT NULL,
    currency             CHAR(3) NOT NULL DEFAULT 'BRL',
    created_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_payout_status CHECK (status IN ('PENDING', 'PROCESSING', 'PAID', 'FAILED', 'CANCELLED')),
    CONSTRAINT ck_payout_amount CHECK (amount > 0)
);

CREATE TABLE onepiece_market.refunds
(
    id                   UUID PRIMARY KEY,
    payment_id           UUID NOT NULL REFERENCES onepiece_market.payments (id),
    provider_refund_id   VARCHAR(200),
    status               VARCHAR(24) NOT NULL,
    amount               NUMERIC(14, 2) NOT NULL,
    currency             CHAR(3) NOT NULL DEFAULT 'BRL',
    reason               VARCHAR(500),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_refund_status CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED')),
    CONSTRAINT ck_refund_amount CHECK (amount > 0)
);

CREATE TABLE onepiece_market.financial_ledger
(
    id             UUID PRIMARY KEY,
    order_id       UUID REFERENCES onepiece_market.orders (id),
    seller_order_id UUID REFERENCES onepiece_market.seller_orders (id),
    payment_id     UUID REFERENCES onepiece_market.payments (id),
    entry_type     VARCHAR(40) NOT NULL,
    amount         NUMERIC(14, 2) NOT NULL,
    currency       CHAR(3) NOT NULL DEFAULT 'BRL',
    reference      VARCHAR(200),
    compensates_id UUID REFERENCES onepiece_market.financial_ledger (id),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_financial_ledger_entry_type CHECK (
        entry_type IN ('PAYMENT', 'COMMISSION', 'PAYOUT', 'REFUND', 'REVERSAL', 'ADJUSTMENT'))
);

CREATE TABLE onepiece_market.payment_webhook_events
(
    id               UUID PRIMARY KEY,
    provider         VARCHAR(60) NOT NULL,
    provider_event_id VARCHAR(200) NOT NULL,
    event_type       VARCHAR(120) NOT NULL,
    payload          JSONB NOT NULL,
    received_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at     TIMESTAMPTZ,
    processing_error VARCHAR(1000),
    CONSTRAINT uk_payment_webhook_event UNIQUE (provider, provider_event_id)
);
