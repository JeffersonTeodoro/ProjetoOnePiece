ALTER TABLE onepiece_market.shipping_quote_snapshots
    ADD COLUMN estimated_delivery_days INTEGER;

ALTER TABLE onepiece_market.shipping_quote_snapshots
    ADD CONSTRAINT shipping_quote_delivery_days_nonnegative
        CHECK (estimated_delivery_days IS NULL OR estimated_delivery_days >= 0);
