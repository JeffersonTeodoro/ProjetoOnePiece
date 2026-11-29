CREATE UNIQUE INDEX uk_active_subscription_per_store_plan
    ON onepiece_market.subscriptions (store_id, plan_id)
    WHERE store_id IS NOT NULL AND status IN ('PENDING', 'ACTIVE', 'PAST_DUE');
