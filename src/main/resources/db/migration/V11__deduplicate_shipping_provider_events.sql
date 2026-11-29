ALTER TABLE onepiece_market.shipment_events
    ADD COLUMN provider VARCHAR(60);

UPDATE onepiece_market.shipment_events
SET provider = 'UNKNOWN'
WHERE provider IS NULL;

ALTER TABLE onepiece_market.shipment_events
    ALTER COLUMN provider SET NOT NULL;

DROP INDEX IF EXISTS onepiece_market.uk_shipment_provider_event;

CREATE UNIQUE INDEX uk_shipment_provider_event
    ON onepiece_market.shipment_events (provider, provider_event_id)
    WHERE provider_event_id IS NOT NULL;
