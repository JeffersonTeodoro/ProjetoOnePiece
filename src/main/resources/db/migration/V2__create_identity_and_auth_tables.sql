CREATE TABLE onepiece_market.users
(
    id            UUID PRIMARY KEY,
    email         VARCHAR(320) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    first_name    VARCHAR(100) NOT NULL,
    last_name     VARCHAR(100) NOT NULL,
    enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_email_normalized CHECK (email = LOWER(email))
);

CREATE TABLE onepiece_market.user_roles
(
    user_id UUID NOT NULL REFERENCES onepiece_market.users (id) ON DELETE CASCADE,
    role    VARCHAR(32) NOT NULL,
    PRIMARY KEY (user_id, role),
    CONSTRAINT ck_user_roles_role CHECK (role IN ('USER', 'SELLER', 'ADMIN', 'SUPER_ADMIN'))
);

CREATE TABLE onepiece_market.refresh_tokens
(
    id         UUID PRIMARY KEY,
    session_id UUID NOT NULL,
    user_id    UUID NOT NULL REFERENCES onepiece_market.users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_refresh_tokens_session ON onepiece_market.refresh_tokens (session_id);
CREATE INDEX idx_refresh_tokens_user ON onepiece_market.refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_active_session ON onepiece_market.refresh_tokens (session_id, expires_at)
    WHERE revoked_at IS NULL;
