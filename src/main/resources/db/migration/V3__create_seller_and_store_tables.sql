CREATE TABLE onepiece_market.seller_profiles
(
    id             UUID PRIMARY KEY,
    user_id        UUID NOT NULL UNIQUE REFERENCES onepiece_market.users (id),
    seller_type    VARCHAR(20) NOT NULL,
    display_name   VARCHAR(160) NOT NULL,
    legal_name     VARCHAR(200),
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_seller_profiles_type CHECK (seller_type IN ('BUSINESS', 'INDIVIDUAL')),
    CONSTRAINT ck_seller_profiles_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED')),
    CONSTRAINT ck_seller_profiles_legal_name CHECK (seller_type <> 'BUSINESS' OR legal_name IS NOT NULL)
);

CREATE TABLE onepiece_market.stores
(
    id               UUID PRIMARY KEY,
    seller_profile_id UUID NOT NULL REFERENCES onepiece_market.seller_profiles (id),
    name             VARCHAR(160) NOT NULL,
    slug             VARCHAR(100) NOT NULL,
    description      VARCHAR(2000),
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_stores_status CHECK (status IN ('PENDING', 'APPROVED', 'SUSPENDED')),
    CONSTRAINT uk_stores_slug UNIQUE (slug)
);

CREATE INDEX idx_stores_public ON onepiece_market.stores (status, name);
CREATE INDEX idx_stores_seller_profile ON onepiece_market.stores (seller_profile_id);

CREATE TABLE onepiece_market.store_members
(
    store_id   UUID NOT NULL REFERENCES onepiece_market.stores (id) ON DELETE CASCADE,
    user_id    UUID NOT NULL REFERENCES onepiece_market.users (id),
    role       VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (store_id, user_id),
    CONSTRAINT ck_store_members_role CHECK (role IN ('OWNER', 'ADMIN', 'MANAGER', 'STAFF'))
);

CREATE INDEX idx_store_members_user ON onepiece_market.store_members (user_id, store_id);

CREATE TABLE onepiece_market.store_addresses
(
    store_id     UUID PRIMARY KEY REFERENCES onepiece_market.stores (id) ON DELETE CASCADE,
    street       VARCHAR(200) NOT NULL,
    number       VARCHAR(30) NOT NULL,
    complement   VARCHAR(100),
    district     VARCHAR(100) NOT NULL,
    city         VARCHAR(100) NOT NULL,
    state        VARCHAR(100) NOT NULL,
    postal_code  VARCHAR(20) NOT NULL,
    country_code CHAR(2) NOT NULL DEFAULT 'BR'
);

CREATE TABLE onepiece_market.store_settings
(
    store_id               UUID PRIMARY KEY REFERENCES onepiece_market.stores (id) ON DELETE CASCADE,
    public_contact_email   VARCHAR(320),
    public_contact_phone   VARCHAR(30),
    accepts_orders         BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
