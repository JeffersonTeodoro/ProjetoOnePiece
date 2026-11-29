ALTER TABLE onepiece_market.addresses
    ALTER COLUMN country_code TYPE VARCHAR(2)
        USING rtrim(country_code)::VARCHAR(2);

ALTER TABLE onepiece_market.store_addresses
    ALTER COLUMN country_code TYPE VARCHAR(2)
        USING rtrim(country_code)::VARCHAR(2);

ALTER TABLE onepiece_market.price_snapshots
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);

ALTER TABLE onepiece_market.listings
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);

ALTER TABLE onepiece_market.orders
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);

ALTER TABLE onepiece_market.seller_orders
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);

ALTER TABLE onepiece_market.payments
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);

ALTER TABLE onepiece_market.payment_splits
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);

ALTER TABLE onepiece_market.payouts
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);

ALTER TABLE onepiece_market.refunds
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);

ALTER TABLE onepiece_market.financial_ledger
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);

ALTER TABLE onepiece_market.plans
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);

ALTER TABLE onepiece_market.shipping_quote_snapshots
    ALTER COLUMN currency TYPE VARCHAR(3)
        USING rtrim(currency)::VARCHAR(3);
