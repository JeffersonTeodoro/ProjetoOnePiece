CREATE TABLE onepiece_market.shipments
(
    id                     UUID PRIMARY KEY,
    seller_order_id        UUID NOT NULL UNIQUE REFERENCES onepiece_market.seller_orders (id),
    provider               VARCHAR(60),
    provider_shipment_id   VARCHAR(200),
    tracking_code          VARCHAR(120),
    status                 VARCHAR(24) NOT NULL,
    carrier                VARCHAR(120),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_shipment_status CHECK (
        status IN ('PENDING', 'LABEL_CREATED', 'SHIPPED', 'IN_TRANSIT', 'DELIVERED', 'EXCEPTION', 'CANCELLED'))
);

CREATE TABLE onepiece_market.shipment_events
(
    id               UUID PRIMARY KEY,
    shipment_id      UUID NOT NULL REFERENCES onepiece_market.shipments (id),
    provider_event_id VARCHAR(200),
    status           VARCHAR(24) NOT NULL,
    description      VARCHAR(1000),
    occurred_at      TIMESTAMPTZ NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE onepiece_market.reviews
(
    id              UUID PRIMARY KEY,
    seller_order_id UUID NOT NULL REFERENCES onepiece_market.seller_orders (id),
    store_id        UUID NOT NULL REFERENCES onepiece_market.stores (id),
    buyer_id        UUID NOT NULL REFERENCES onepiece_market.users (id),
    rating          SMALLINT NOT NULL,
    comment         VARCHAR(2000),
    status          VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    moderated_by    UUID REFERENCES onepiece_market.users (id),
    moderated_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_review_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT ck_review_status CHECK (status IN ('PUBLISHED', 'HIDDEN', 'REMOVED')),
    CONSTRAINT uk_review_per_seller_order UNIQUE (seller_order_id)
);

CREATE TABLE onepiece_market.disputes
(
    id              UUID PRIMARY KEY,
    seller_order_id UUID NOT NULL REFERENCES onepiece_market.seller_orders (id),
    opened_by       UUID NOT NULL REFERENCES onepiece_market.users (id),
    reason          VARCHAR(1000) NOT NULL,
    status          VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    resolution      VARCHAR(2000),
    resolved_by     UUID REFERENCES onepiece_market.users (id),
    resolved_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_dispute_status CHECK (status IN ('OPEN', 'UNDER_REVIEW', 'RESOLVED', 'REJECTED'))
);

CREATE TABLE onepiece_market.plans
(
    id                 UUID PRIMARY KEY,
    code               VARCHAR(80) NOT NULL UNIQUE,
    name               VARCHAR(160) NOT NULL,
    plan_type          VARCHAR(30) NOT NULL,
    price              NUMERIC(12, 2) NOT NULL,
    currency           CHAR(3) NOT NULL DEFAULT 'BRL',
    commission_percent NUMERIC(5, 2),
    benefits           JSONB NOT NULL DEFAULT '{}'::JSONB,
    active             BOOLEAN NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_plan_type CHECK (plan_type IN ('FREE', 'STORE', 'COLLECTOR')),
    CONSTRAINT ck_plan_price CHECK (price >= 0),
    CONSTRAINT ck_plan_commission CHECK (
        commission_percent IS NULL OR (commission_percent >= 0 AND commission_percent <= 100))
);

CREATE TABLE onepiece_market.subscriptions
(
    id                   UUID PRIMARY KEY,
    user_id              UUID NOT NULL REFERENCES onepiece_market.users (id),
    store_id             UUID REFERENCES onepiece_market.stores (id),
    plan_id              UUID NOT NULL REFERENCES onepiece_market.plans (id),
    provider             VARCHAR(60),
    provider_subscription_id VARCHAR(200),
    status               VARCHAR(24) NOT NULL,
    starts_at            TIMESTAMPTZ NOT NULL,
    ends_at              TIMESTAMPTZ,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_subscription_status CHECK (
        status IN ('PENDING', 'ACTIVE', 'PAST_DUE', 'CANCELLED', 'EXPIRED')),
    CONSTRAINT ck_subscription_owner CHECK (store_id IS NULL OR store_id IS NOT NULL)
);

CREATE UNIQUE INDEX uk_active_subscription_per_user
    ON onepiece_market.subscriptions (user_id, plan_id)
    WHERE status IN ('PENDING', 'ACTIVE', 'PAST_DUE') AND store_id IS NULL;

CREATE TABLE onepiece_market.api_usage
(
    id                UUID PRIMARY KEY,
    provider          VARCHAR(60) NOT NULL,
    operation         VARCHAR(120) NOT NULL,
    requested_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    succeeded         BOOLEAN NOT NULL,
    http_status       INTEGER,
    credits_charged   INTEGER,
    credits_remaining INTEGER,
    duration_ms       BIGINT,
    error_code        VARCHAR(100),
    CONSTRAINT ck_api_usage_credits CHECK (credits_charged IS NULL OR credits_charged >= 0)
);

CREATE INDEX idx_api_usage_provider_time ON onepiece_market.api_usage (provider, requested_at DESC);

CREATE TABLE onepiece_market.audit_logs
(
    id             UUID PRIMARY KEY,
    actor_user_id  UUID REFERENCES onepiece_market.users (id),
    action         VARCHAR(160) NOT NULL,
    target_type    VARCHAR(100) NOT NULL,
    target_id      UUID,
    details        JSONB,
    source_ip      INET,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_logs_target_time ON onepiece_market.audit_logs (target_type, target_id, created_at DESC);

CREATE TABLE onepiece_market.email_action_tokens
(
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES onepiece_market.users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    action      VARCHAR(24) NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_email_action_type CHECK (action IN ('VERIFY_EMAIL', 'RESET_PASSWORD'))
);

CREATE INDEX idx_email_tokens_user_action ON onepiece_market.email_action_tokens (user_id, action, expires_at);

CREATE TABLE onepiece_market.notifications
(
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES onepiece_market.users (id) ON DELETE CASCADE,
    channel     VARCHAR(20) NOT NULL,
    event_type  VARCHAR(120) NOT NULL,
    payload     JSONB NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts    INTEGER NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at     TIMESTAMPTZ,
    CONSTRAINT ck_notification_channel CHECK (channel IN ('EMAIL', 'IN_APP')),
    CONSTRAINT ck_notification_status CHECK (status IN ('PENDING', 'SENT', 'FAILED'))
);

CREATE INDEX idx_notifications_pending ON onepiece_market.notifications (status, created_at)
    WHERE status = 'PENDING';
