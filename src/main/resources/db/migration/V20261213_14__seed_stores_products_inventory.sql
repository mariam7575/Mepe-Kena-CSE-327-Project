-- Sample stores, products and stock (owner: Member B)
-- Prices are in Taka. Loose items are priced per 100 g; hub spices per 10 g.
-- Heavy cream is deliberately out of stock so the substitution flow
-- (heavy cream -> cooking cream) can be demonstrated.

INSERT INTO stores (code, name, store_type, area, is_online) VALUES
    ('FRESHMART',  'FreshMart',     'PARTNER', 'Dhanmondi',   TRUE),
    ('DAILYBAZAR', 'DailyBazar',    'PARTNER', 'Mirpur',      TRUE),
    ('HUB',        'Mepe Kena Hub', 'HUB',     'Bashundhara', TRUE);

INSERT INTO products (store_id, ingredient_id, name, pack_size, pack_unit, price, sold_loose)
SELECT st.id, i.id, v.product_name, v.pack_size, v.pack_unit, v.price, v.sold_loose
FROM (VALUES
        -- FreshMart
        ('FRESHMART', 'chicken breast',    'Chicken Breast, boneless (loose)', 100,  'g',  45.00,  TRUE),
        ('FRESHMART', 'beef',              'Beef, boneless (loose)',           100,  'g',  80.00,  TRUE),
        ('FRESHMART', 'onion',             'Onion (loose)',                    100,  'g',  9.00,   TRUE),
        ('FRESHMART', 'garlic',            'Garlic (loose)',                   100,  'g',  22.00,  TRUE),
        ('FRESHMART', 'ginger',            'Ginger (loose)',                   100,  'g',  25.00,  TRUE),
        ('FRESHMART', 'tomato',            'Tomato (loose)',                   100,  'g',  10.00,  TRUE),
        ('FRESHMART', 'green chilli',      'Green Chilli (loose)',             100,  'g',  15.00,  TRUE),
        ('FRESHMART', 'spinach',           'Palong Shak / Spinach (loose)',    100,  'g',  8.00,   TRUE),
        ('FRESHMART', 'fresh coriander',   'Fresh Coriander Leaves (loose)',   100,  'g',  30.00,  TRUE),
        ('FRESHMART', 'olive oil',         'Olive Oil 250ml',                  250,  'ml', 450.00, FALSE),
        ('FRESHMART', 'mustard oil',       'Mustard Oil 250ml',                250,  'ml', 95.00,  FALSE),
        ('FRESHMART', 'mustard oil',       'Mustard Oil 500ml',                500,  'ml', 180.00, FALSE),
        ('FRESHMART', 'soybean oil',       'Soybean Oil 1L',                   1000, 'ml', 190.00, FALSE),
        ('FRESHMART', 'salt',              'Iodized Salt 500g',                500,  'g',  25.00,  FALSE),
        ('FRESHMART', 'turmeric powder',   'Turmeric Powder 100g',             100,  'g',  60.00,  FALSE),
        ('FRESHMART', 'red chilli powder', 'Red Chilli Powder 100g',           100,  'g',  70.00,  FALSE),
        ('FRESHMART', 'coriander powder',  'Coriander Powder 100g',            100,  'g',  55.00,  FALSE),
        ('FRESHMART', 'cumin powder',      'Cumin Powder 100g',                100,  'g',  90.00,  FALSE),
        ('FRESHMART', 'cumin seeds',       'Cumin Seeds 100g',                 100,  'g',  80.00,  FALSE),
        ('FRESHMART', 'garam masala',      'Garam Masala 50g',                 50,   'g',  75.00,  FALSE),
        ('FRESHMART', 'ginger paste',      'Ginger Paste 200g',                200,  'g',  90.00,  FALSE),
        ('FRESHMART', 'garlic paste',      'Garlic Paste 200g',                200,  'g',  90.00,  FALSE),
        ('FRESHMART', 'bay leaf',          'Bay Leaves 20g',                   20,   'g',  20.00,  FALSE),
        ('FRESHMART', 'cinnamon stick',    'Cinnamon Sticks 50g',              50,   'g',  70.00,  FALSE),
        ('FRESHMART', 'green cardamom',    'Green Cardamom 25g',               25,   'g',  110.00, FALSE),
        ('FRESHMART', 'nigella seeds',     'Nigella Seeds (Kalonji) 100g',     100,  'g',  50.00,  FALSE),
        ('FRESHMART', 'dried red chilli',  'Dried Red Chilli 100g',            100,  'g',  60.00,  FALSE),
        ('FRESHMART', 'red lentils',       'Red Masoor Dal 500g',              500,  'g',  75.00,  FALSE),
        ('FRESHMART', 'red lentils',       'Red Masoor Dal 1kg',               1000, 'g',  140.00, FALSE),
        ('FRESHMART', 'ghee',              'Pure Ghee 200g',                   200,  'g',  320.00, FALSE),
        -- DailyBazar
        ('DAILYBAZAR', 'chicken thigh',      'Chicken Thigh, boneless (loose)', 100,  'g',  38.00,  TRUE),
        ('DAILYBAZAR', 'beef',               'Beef, boneless (loose)',          100,  'g',  78.00,  TRUE),
        ('DAILYBAZAR', 'onion',              'Onion (loose)',                   100,  'g',  10.00,  TRUE),
        ('DAILYBAZAR', 'spinach',            'Spinach (loose)',                 100,  'g',  9.00,   TRUE),
        ('DAILYBAZAR', 'red amaranth',       'Lal Shak / Red Amaranth (loose)', 100,  'g',  7.00,   TRUE),
        ('DAILYBAZAR', 'fresh basil',        'Fresh Basil 20g',                 20,   'g',  60.00,  FALSE),
        ('DAILYBAZAR', 'mustard oil',        'Mustard Oil 1L',                  1000, 'ml', 330.00, FALSE),
        ('DAILYBAZAR', 'salt',               'Iodized Salt 1kg',                1000, 'g',  42.00,  FALSE),
        ('DAILYBAZAR', 'black pepper',       'Black Pepper Powder 50g',         50,   'g',  110.00, FALSE),
        ('DAILYBAZAR', 'all-purpose flour',  'All-Purpose Flour (Maida) 1kg',   1000, 'g',  75.00,  FALSE),
        ('DAILYBAZAR', 'butter',             'Butter 100g',                     100,  'g',  160.00, FALSE),
        ('DAILYBAZAR', 'butter',             'Butter 200g',                     200,  'g',  300.00, FALSE),
        ('DAILYBAZAR', 'heavy cream',        'Heavy Cream 200ml',               200,  'ml', 260.00, FALSE),
        ('DAILYBAZAR', 'cooking cream',      'Cooking Cream 200ml',             200,  'ml', 180.00, FALSE),
        ('DAILYBAZAR', 'parmesan cheese',    'Parmesan Cheese 100g',            100,  'g',  550.00, FALSE),
        ('DAILYBAZAR', 'sun-dried tomatoes', 'Sun-Dried Tomatoes 100g',         100,  'g',  420.00, FALSE),
        ('DAILYBAZAR', 'italian seasoning',  'Italian Seasoning 20g',           20,   'g',  180.00, FALSE),
        ('DAILYBAZAR', 'red chilli flakes',  'Red Chilli Flakes 30g',           30,   'g',  120.00, FALSE),
        ('DAILYBAZAR', 'chicken stock',      'Chicken Stock 500ml',             500,  'ml', 220.00, FALSE),
        ('DAILYBAZAR', 'lemon juice',        'Lemon Juice 250ml',               250,  'ml', 150.00, FALSE),
        -- Mepe Kena Hub: spices packed to the exact amount, priced per 10 g
        ('HUB', 'turmeric powder',   'Turmeric Powder (exact pack)',   10, 'g', 7.00,  TRUE),
        ('HUB', 'red chilli powder', 'Red Chilli Powder (exact pack)', 10, 'g', 8.00,  TRUE),
        ('HUB', 'cumin powder',      'Cumin Powder (exact pack)',      10, 'g', 10.00, TRUE),
        ('HUB', 'garam masala',      'Garam Masala (exact pack)',      10, 'g', 16.00, TRUE),
        ('HUB', 'nigella seeds',     'Nigella Seeds (exact pack)',     10, 'g', 6.00,  TRUE)
     ) AS v (store_code, ingredient, product_name, pack_size, pack_unit, price, sold_loose)
JOIN stores st ON st.code = v.store_code
JOIN ingredients i ON i.name = v.ingredient;

-- Stock: 40 units of everything, except heavy cream (0) for the substitution demo.
INSERT INTO inventory (product_id, stock_units)
SELECT p.id, CASE WHEN p.name = 'Heavy Cream 200ml' THEN 0 ELSE 40 END
FROM products p;
