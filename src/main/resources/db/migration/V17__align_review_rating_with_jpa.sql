ALTER TABLE onepiece_market.reviews
    ALTER COLUMN rating TYPE INTEGER
        USING rating::INTEGER;
