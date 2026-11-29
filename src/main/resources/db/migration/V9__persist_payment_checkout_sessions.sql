ALTER TABLE onepiece_market.payments
    ADD COLUMN checkout_url VARCHAR(1000);

CREATE UNIQUE INDEX uk_payment_order ON onepiece_market.payments (order_id);

ALTER TABLE onepiece_market.subscriptions
    DROP CONSTRAINT ck_subscription_owner;
