ALTER TABLE onepiece_market.payments
    ADD COLUMN client_idempotency_key VARCHAR(160);

UPDATE onepiece_market.payments
SET client_idempotency_key = idempotency_key
WHERE client_idempotency_key IS NULL;

ALTER TABLE onepiece_market.payments
    ALTER COLUMN client_idempotency_key SET NOT NULL;
