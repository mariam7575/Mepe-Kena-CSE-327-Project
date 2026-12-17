-- Leftovers go to the pantry instead of buying exact portions from a hub (owner: Member B)

-- 1. Remove the Mepe Kena Hub and its exact-portion spices.
--    (Their inventory rows are removed by ON DELETE CASCADE.)
DELETE FROM products WHERE store_id IN (SELECT id FROM stores WHERE code = 'HUB');
DELETE FROM stores WHERE code = 'HUB';

-- 2. Remember which ingredient each order line was bought for, so the
--    PantryObserver (delivery package) can add pack leftovers to the pantry
--    once the order is delivered.
ALTER TABLE order_items ADD COLUMN ingredient VARCHAR(100);
