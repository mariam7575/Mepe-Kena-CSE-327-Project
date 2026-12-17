-- Checkout: turning a cart into an order (owner: Member B)
-- Order tracking tables come from Abidjan's V20261217_01__delivery_observer.sql.

-- The order remembers which recipe it was for.
ALTER TABLE orders ADD COLUMN recipe_name VARCHAR(120) DEFAULT 'Groceries' NOT NULL;

-- Cart items come from the partner stores' own systems (Adapter pattern), so an
-- order line may not match a row in our products table. Name, store and price
-- are already copied onto the line, so the link is optional.
ALTER TABLE order_items ALTER COLUMN product_id DROP NOT NULL;
