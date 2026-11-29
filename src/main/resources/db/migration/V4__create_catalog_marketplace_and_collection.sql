CREATE TABLE onepiece_market.editions
(
    id                UUID PRIMARY KEY,
    source             VARCHAR(40) NOT NULL,
    external_id        VARCHAR(100),
    code               VARCHAR(40) NOT NULL,
    name               VARCHAR(200) NOT NULL,
    name_en            VARCHAR(200),
    name_pt            VARCHAR(200),
    release_date       DATE,
    edition_group      VARCHAR(40),
    grouped_under_code VARCHAR(40),
    icon_url           TEXT,
    cards_url          TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_editions_source_code UNIQUE (source, code)
);

CREATE TABLE onepiece_market.cards
(
    id             UUID PRIMARY KEY,
    source         VARCHAR(40) NOT NULL,
    external_id    VARCHAR(100),
    name           VARCHAR(240) NOT NULL,
    name_alt       VARCHAR(240),
    character_name VARCHAR(240),
    card_code      VARCHAR(80),
    rarity         VARCHAR(80),
    card_type      VARCHAR(120),
    colors         VARCHAR(120),
    cost           INTEGER,
    power          INTEGER,
    counter_value  INTEGER,
    attribute      VARCHAR(80),
    artist         VARCHAR(240),
    description    TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_cards_source_external UNIQUE (source, external_id)
);

CREATE INDEX idx_cards_name_lower ON onepiece_market.cards (LOWER(name));
CREATE INDEX idx_cards_character_lower ON onepiece_market.cards (LOWER(character_name));
CREATE INDEX idx_cards_code_lower ON onepiece_market.cards (LOWER(card_code));
CREATE INDEX idx_cards_rarity ON onepiece_market.cards (rarity);

CREATE TABLE onepiece_market.card_printings
(
    id              UUID PRIMARY KEY,
    card_id         UUID NOT NULL REFERENCES onepiece_market.cards (id),
    edition_id      UUID NOT NULL REFERENCES onepiece_market.editions (id),
    source          VARCHAR(40) NOT NULL,
    external_id     VARCHAR(100),
    collector_number VARCHAR(80) NOT NULL,
    rarity          VARCHAR(80),
    rarity_code     VARCHAR(40),
    artist          VARCHAR(240),
    release_date    DATE,
    variant         VARCHAR(100) NOT NULL DEFAULT 'STANDARD',
    is_alternate_art BOOLEAN NOT NULL DEFAULT FALSE,
    language        VARCHAR(16) NOT NULL DEFAULT 'UNSPECIFIED',
    finish          VARCHAR(40) NOT NULL DEFAULT 'STANDARD',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_card_printing UNIQUE (card_id, edition_id, collector_number, variant, language, finish)
);

CREATE INDEX idx_printings_edition ON onepiece_market.card_printings (edition_id, collector_number);
CREATE INDEX idx_printings_card ON onepiece_market.card_printings (card_id);

CREATE TABLE onepiece_market.card_images
(
    id               UUID PRIMARY KEY,
    printing_id      UUID NOT NULL REFERENCES onepiece_market.card_printings (id) ON DELETE CASCADE,
    image_url        TEXT NOT NULL,
    image_type       VARCHAR(40) NOT NULL DEFAULT 'CARD',
    language         VARCHAR(16),
    source           VARCHAR(40) NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_card_image UNIQUE (printing_id, image_url)
);

CREATE TABLE onepiece_market.price_snapshots
(
    id               UUID PRIMARY KEY,
    printing_id      UUID NOT NULL REFERENCES onepiece_market.card_printings (id),
    source           VARCHAR(60) NOT NULL,
    price_kind       VARCHAR(30) NOT NULL,
    finish           VARCHAR(40) NOT NULL DEFAULT 'STANDARD',
    currency         CHAR(3) NOT NULL DEFAULT 'BRL',
    minimum_price    NUMERIC(12, 2),
    average_price    NUMERIC(12, 2),
    maximum_price    NUMERIC(12, 2),
    observed_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_price_snapshot_kind CHECK (price_kind IN ('REFERENCE', 'BUYLIST')),
    CONSTRAINT ck_price_snapshot_amounts CHECK (
        (minimum_price IS NULL OR minimum_price >= 0)
        AND (average_price IS NULL OR average_price >= 0)
        AND (maximum_price IS NULL OR maximum_price >= 0))
);

CREATE INDEX idx_price_snapshot_printing_time
    ON onepiece_market.price_snapshots (printing_id, price_kind, finish, observed_at DESC);

CREATE TABLE onepiece_market.addresses
(
    id           UUID PRIMARY KEY,
    user_id      UUID NOT NULL REFERENCES onepiece_market.users (id) ON DELETE CASCADE,
    label        VARCHAR(80) NOT NULL,
    recipient    VARCHAR(160) NOT NULL,
    phone        VARCHAR(30) NOT NULL,
    street       VARCHAR(200) NOT NULL,
    number       VARCHAR(30) NOT NULL,
    complement   VARCHAR(100),
    district     VARCHAR(100) NOT NULL,
    city         VARCHAR(100) NOT NULL,
    state        VARCHAR(100) NOT NULL,
    postal_code  VARCHAR(20) NOT NULL,
    country_code CHAR(2) NOT NULL DEFAULT 'BR',
    is_default   BOOLEAN NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_addresses_user ON onepiece_market.addresses (user_id);
CREATE UNIQUE INDEX uk_addresses_default_per_user ON onepiece_market.addresses (user_id) WHERE is_default;

CREATE TABLE onepiece_market.listings
(
    id               UUID PRIMARY KEY,
    store_id         UUID NOT NULL REFERENCES onepiece_market.stores (id),
    printing_id      UUID NOT NULL REFERENCES onepiece_market.card_printings (id),
    title            VARCHAR(240) NOT NULL,
    description      VARCHAR(2000),
    condition        VARCHAR(24) NOT NULL,
    language         VARCHAR(16) NOT NULL,
    variant          VARCHAR(100) NOT NULL DEFAULT 'STANDARD',
    finish           VARCHAR(40) NOT NULL DEFAULT 'STANDARD',
    unit_price       NUMERIC(12, 2) NOT NULL,
    currency         CHAR(3) NOT NULL DEFAULT 'BRL',
    status           VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_listings_condition CHECK (
        condition IN ('MINT', 'NEAR_MINT', 'EXCELLENT', 'GOOD', 'LIGHT_PLAYED', 'PLAYED', 'POOR')),
    CONSTRAINT ck_listings_status CHECK (status IN ('DRAFT', 'ACTIVE', 'PAUSED', 'SOLD', 'REMOVED')),
    CONSTRAINT ck_listings_unit_price CHECK (unit_price > 0)
);

CREATE INDEX idx_listings_store_status ON onepiece_market.listings (store_id, status);
CREATE INDEX idx_listings_printing_status_price ON onepiece_market.listings (printing_id, status, unit_price);

CREATE TABLE onepiece_market.inventory
(
    listing_id UUID PRIMARY KEY REFERENCES onepiece_market.listings (id) ON DELETE CASCADE,
    available  INTEGER NOT NULL DEFAULT 0,
    reserved   INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_inventory_non_negative CHECK (available >= 0 AND reserved >= 0)
);

CREATE TABLE onepiece_market.listing_images
(
    id         UUID PRIMARY KEY,
    listing_id UUID NOT NULL REFERENCES onepiece_market.listings (id) ON DELETE CASCADE,
    image_url  TEXT NOT NULL,
    position   INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE onepiece_market.listing_status_history
(
    id         UUID PRIMARY KEY,
    listing_id UUID NOT NULL REFERENCES onepiece_market.listings (id),
    old_status VARCHAR(20),
    new_status VARCHAR(20) NOT NULL,
    changed_by UUID REFERENCES onepiece_market.users (id),
    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE onepiece_market.collections
(
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL UNIQUE REFERENCES onepiece_market.users (id) ON DELETE CASCADE,
    name       VARCHAR(120) NOT NULL DEFAULT 'Minha coleção',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE onepiece_market.collection_categories
(
    id            UUID PRIMARY KEY,
    collection_id UUID NOT NULL REFERENCES onepiece_market.collections (id) ON DELETE CASCADE,
    name          VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_collection_category_name UNIQUE (collection_id, name)
);

CREATE TABLE onepiece_market.collection_items
(
    id              UUID PRIMARY KEY,
    collection_id   UUID NOT NULL REFERENCES onepiece_market.collections (id) ON DELETE CASCADE,
    printing_id     UUID NOT NULL REFERENCES onepiece_market.card_printings (id),
    category_id     UUID REFERENCES onepiece_market.collection_categories (id) ON DELETE SET NULL,
    quantity        INTEGER NOT NULL,
    condition       VARCHAR(24) NOT NULL,
    language        VARCHAR(16) NOT NULL,
    variant         VARCHAR(100) NOT NULL DEFAULT 'STANDARD',
    paid_unit_price NUMERIC(12, 2),
    acquired_at     DATE,
    favorite        BOOLEAN NOT NULL DEFAULT FALSE,
    notes           VARCHAR(1000),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_collection_item_quantity CHECK (quantity > 0),
    CONSTRAINT ck_collection_item_paid CHECK (paid_unit_price IS NULL OR paid_unit_price >= 0),
    CONSTRAINT ck_collection_item_condition CHECK (
        condition IN ('MINT', 'NEAR_MINT', 'EXCELLENT', 'GOOD', 'LIGHT_PLAYED', 'PLAYED', 'POOR')),
    CONSTRAINT uk_collection_printing_variant UNIQUE (
        collection_id, printing_id, condition, language, variant)
);

CREATE INDEX idx_collection_items_collection ON onepiece_market.collection_items (collection_id);
CREATE INDEX idx_collection_items_printing ON onepiece_market.collection_items (printing_id);

CREATE TABLE onepiece_market.collection_item_history
(
    id               UUID PRIMARY KEY,
    collection_id    UUID NOT NULL REFERENCES onepiece_market.collections (id) ON DELETE CASCADE,
    collection_item_id UUID REFERENCES onepiece_market.collection_items (id) ON DELETE SET NULL,
    event_type       VARCHAR(30) NOT NULL,
    old_quantity     INTEGER,
    new_quantity     INTEGER,
    details          JSONB,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE onepiece_market.collection_price_snapshots
(
    id          UUID PRIMARY KEY,
    collection_id UUID NOT NULL REFERENCES onepiece_market.collections (id) ON DELETE CASCADE,
    estimated_value NUMERIC(14, 2) NOT NULL,
    source      VARCHAR(60) NOT NULL,
    captured_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_collection_estimate_non_negative CHECK (estimated_value >= 0)
);
