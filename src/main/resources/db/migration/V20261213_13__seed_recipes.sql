-- Sample recipes (owner: Member B)
-- Every recipe is stored for 1 serving (base_servings = 1).
-- The view recipe_quantities_by_servings at the end lists each recipe for 1 and 2 servings.
-- Rows are linked by slug and ingredient name, never by hard-coded IDs,
-- so this works on H2 and PostgreSQL.

-- Ingredients ---------------------------------------------------------------
-- grams_per_tsp: weight of one level teaspoon (for spoon measures).
-- grams_per_piece: weight of one piece / clove / leaf.
INSERT INTO ingredients (name, category, purchase_type, retail_unit, grams_per_tsp, grams_per_piece, is_common_staple) VALUES
    ('chicken breast',     'MEAT',      'LOOSE',    'g',  NULL,  175,  FALSE),
    ('chicken thigh',      'MEAT',      'LOOSE',    'g',  NULL,  120,  FALSE),
    ('beef',               'MEAT',      'LOOSE',    'g',  NULL,  NULL, FALSE),
    ('onion',              'VEGETABLE', 'LOOSE',    'g',  NULL,  150,  FALSE),
    ('garlic',             'VEGETABLE', 'LOOSE',    'g',  NULL,  5,    FALSE),
    ('ginger',             'VEGETABLE', 'LOOSE',    'g',  2,     NULL, FALSE),
    ('tomato',             'VEGETABLE', 'LOOSE',    'g',  NULL,  120,  FALSE),
    ('green chilli',       'VEGETABLE', 'LOOSE',    'g',  NULL,  4,    FALSE),
    ('spinach',            'VEGETABLE', 'LOOSE',    'g',  NULL,  NULL, FALSE),
    ('red amaranth',       'VEGETABLE', 'LOOSE',    'g',  NULL,  NULL, FALSE),
    ('sun-dried tomatoes', 'VEGETABLE', 'PACKAGED', 'g',  NULL,  6,    FALSE),
    ('fresh coriander',    'HERB',      'LOOSE',    'g',  0.35,  NULL, FALSE),
    ('fresh basil',        'HERB',      'PACKAGED', 'g',  0.3,   0.5,  FALSE),
    ('butter',             'DAIRY',     'PACKAGED', 'g',  4.7,   NULL, FALSE),
    ('ghee',               'DAIRY',     'PACKAGED', 'g',  4.5,   NULL, FALSE),
    ('heavy cream',        'DAIRY',     'PACKAGED', 'ml', NULL,  NULL, FALSE),
    ('cooking cream',      'DAIRY',     'PACKAGED', 'ml', NULL,  NULL, FALSE),
    ('parmesan cheese',    'DAIRY',     'PACKAGED', 'g',  1.7,   NULL, FALSE),
    ('olive oil',          'OIL',       'PACKAGED', 'ml', NULL,  NULL, TRUE),
    ('mustard oil',        'OIL',       'PACKAGED', 'ml', NULL,  NULL, TRUE),
    ('soybean oil',        'OIL',       'PACKAGED', 'ml', NULL,  NULL, TRUE),
    ('salt',               'SPICE',     'PACKAGED', 'g',  6,     NULL, TRUE),
    ('black pepper',       'SPICE',     'PACKAGED', 'g',  2.3,   NULL, TRUE),
    ('turmeric powder',    'SPICE',     'PACKAGED', 'g',  3,     NULL, TRUE),
    ('red chilli powder',  'SPICE',     'PACKAGED', 'g',  2.7,   NULL, TRUE),
    ('coriander powder',   'SPICE',     'PACKAGED', 'g',  2,     NULL, FALSE),
    ('cumin powder',       'SPICE',     'PACKAGED', 'g',  2.1,   NULL, FALSE),
    ('cumin seeds',        'SPICE',     'PACKAGED', 'g',  2.1,   NULL, FALSE),
    ('garam masala',       'SPICE',     'PACKAGED', 'g',  2,     NULL, FALSE),
    ('ginger paste',       'SPICE',     'PACKAGED', 'g',  5,     NULL, FALSE),
    ('garlic paste',       'SPICE',     'PACKAGED', 'g',  5,     NULL, FALSE),
    ('bay leaf',           'SPICE',     'PACKAGED', 'g',  NULL,  0.2,  FALSE),
    ('cinnamon stick',     'SPICE',     'PACKAGED', 'g',  NULL,  2,    FALSE),
    ('green cardamom',     'SPICE',     'PACKAGED', 'g',  NULL,  0.2,  FALSE),
    ('nigella seeds',      'SPICE',     'PACKAGED', 'g',  2.5,   NULL, FALSE),
    ('dried red chilli',   'SPICE',     'PACKAGED', 'g',  NULL,  0.5,  FALSE),
    ('red chilli flakes',  'SPICE',     'PACKAGED', 'g',  1.8,   NULL, FALSE),
    ('italian seasoning',  'SPICE',     'PACKAGED', 'g',  1,     NULL, FALSE),
    ('red lentils',        'PULSE',     'PACKAGED', 'g',  NULL,  NULL, FALSE),
    ('all-purpose flour',  'GRAIN',     'PACKAGED', 'g',  2.6,   NULL, TRUE),
    ('chicken stock',      'PANTRY',    'PACKAGED', 'ml', NULL,  NULL, FALSE),
    ('lemon juice',        'PANTRY',    'PACKAGED', 'ml', NULL,  NULL, FALSE),
    ('water',              'PANTRY',    'NOT_SOLD', 'ml', NULL,  NULL, TRUE);

-- Recipes -------------------------------------------------------------------
INSERT INTO recipes (slug, title, cuisine, description, prep_minutes, cook_minutes, base_servings) VALUES
    ('marry-me-chicken', 'Marry Me Chicken', 'Italian-American',
     'Seared chicken breast simmered in a creamy garlic, sun-dried tomato and parmesan sauce.',
     10, 25, 1),
    ('beef-bhuna', 'Beef Bhuna', 'Bangladeshi',
     'Slow-cooked beef fried down with onion and whole spices until the masala turns dark and clings to the meat.',
     45, 90, 1),
    ('red-masoor-dal', 'Red Masoor Dal', 'Indian',
     'Soft red lentils finished with a tadka of cumin, garlic, onion and tomato in ghee.',
     10, 25, 1),
    ('palong-shak', 'Palong Shak', 'Bangladeshi',
     'Spinach stir-fried in mustard oil with garlic, nigella seeds and dried red chilli.',
     10, 10, 1);

-- Dietary tags --------------------------------------------------------------
INSERT INTO recipe_dietary_tags (recipe_id, tag)
SELECT r.id, v.tag
FROM (VALUES
        ('marry-me-chicken', 'HALAL'),
        ('beef-bhuna',       'HALAL'),
        ('beef-bhuna',       'GLUTEN_FREE'),
        ('beef-bhuna',       'DAIRY_FREE'),
        ('red-masoor-dal',   'VEGETARIAN'),
        ('red-masoor-dal',   'HALAL'),
        ('red-masoor-dal',   'GLUTEN_FREE'),
        ('palong-shak',      'VEGETARIAN'),
        ('palong-shak',      'VEGAN'),
        ('palong-shak',      'HALAL'),
        ('palong-shak',      'GLUTEN_FREE'),
        ('palong-shak',      'DAIRY_FREE')
     ) AS v (slug, tag)
JOIN recipes r ON r.slug = v.slug;

-- Quantities for 1 serving --------------------------------------------------
INSERT INTO recipe_quantities (recipe_id, ingredient_id, quantity, unit, preparation, is_optional, sort_order)
SELECT r.id, i.id, v.quantity, v.unit, v.preparation, v.is_optional, v.sort_order
FROM (VALUES
        -- Marry Me Chicken
        ('marry-me-chicken', 'chicken breast',     175,   'g',     'boneless, about 1 breast', FALSE, 1),
        ('marry-me-chicken', 'salt',               0.25,  'tsp',   NULL,                       FALSE, 2),
        ('marry-me-chicken', 'black pepper',       1,     'pinch', NULL,                       FALSE, 3),
        ('marry-me-chicken', 'all-purpose flour',  1.5,   'tsp',   'for dusting',              FALSE, 4),
        ('marry-me-chicken', 'olive oil',          1,     'tsp',   NULL,                       FALSE, 5),
        ('marry-me-chicken', 'butter',             0.5,   'tbsp',  NULL,                       FALSE, 6),
        ('marry-me-chicken', 'garlic',             1,     'clove', 'minced',                   FALSE, 7),
        ('marry-me-chicken', 'italian seasoning',  0.25,  'tsp',   NULL,                       FALSE, 8),
        ('marry-me-chicken', 'red chilli flakes',  1,     'pinch', NULL,                       TRUE,  9),
        ('marry-me-chicken', 'chicken stock',      60,    'ml',    NULL,                       FALSE, 10),
        ('marry-me-chicken', 'heavy cream',        45,    'ml',    NULL,                       FALSE, 11),
        ('marry-me-chicken', 'sun-dried tomatoes', 15,    'g',     'chopped',                  FALSE, 12),
        ('marry-me-chicken', 'parmesan cheese',    15,    'g',     'finely grated',            FALSE, 13),
        ('marry-me-chicken', 'fresh basil',        2,     'g',     'torn, to garnish',         FALSE, 14),
        -- Beef Bhuna
        ('beef-bhuna', 'beef',               200,   'g',     'boneless, 4 cm cubes',        FALSE, 1),
        ('beef-bhuna', 'onion',              110,   'g',     'thinly sliced',               FALSE, 2),
        ('beef-bhuna', 'mustard oil',        2,     'tbsp',  NULL,                          FALSE, 3),
        ('beef-bhuna', 'ginger paste',       1,     'tsp',   NULL,                          FALSE, 4),
        ('beef-bhuna', 'garlic paste',       1,     'tsp',   NULL,                          FALSE, 5),
        ('beef-bhuna', 'turmeric powder',    0.25,  'tsp',   NULL,                          FALSE, 6),
        ('beef-bhuna', 'red chilli powder',  0.5,   'tsp',   NULL,                          FALSE, 7),
        ('beef-bhuna', 'coriander powder',   0.5,   'tsp',   NULL,                          FALSE, 8),
        ('beef-bhuna', 'cumin powder',       0.5,   'tsp',   NULL,                          FALSE, 9),
        ('beef-bhuna', 'salt',               0.75,  'tsp',   NULL,                          FALSE, 10),
        ('beef-bhuna', 'bay leaf',           1,     'piece', NULL,                          FALSE, 11),
        ('beef-bhuna', 'cinnamon stick',     1,     'piece', '2 cm piece',                  FALSE, 12),
        ('beef-bhuna', 'green cardamom',     1,     'piece', 'lightly crushed',             FALSE, 13),
        ('beef-bhuna', 'green chilli',       2,     'piece', 'slit',                        FALSE, 14),
        ('beef-bhuna', 'garam masala',       0.25,  'tsp',   NULL,                          FALSE, 15),
        ('beef-bhuna', 'water',              60,    'ml',    'added a little at a time',    FALSE, 16),
        -- Red Masoor Dal
        ('red-masoor-dal', 'red lentils',       50,    'g',     'rinsed until the water runs clear', FALSE, 1),
        ('red-masoor-dal', 'water',             250,   'ml',    NULL,                    FALSE, 2),
        ('red-masoor-dal', 'turmeric powder',   0.25,  'tsp',   NULL,                    FALSE, 3),
        ('red-masoor-dal', 'salt',              0.5,   'tsp',   NULL,                    FALSE, 4),
        ('red-masoor-dal', 'ghee',              1.5,   'tsp',   NULL,                    FALSE, 5),
        ('red-masoor-dal', 'cumin seeds',       0.25,  'tsp',   NULL,                    FALSE, 6),
        ('red-masoor-dal', 'garlic',            1,     'clove', 'chopped',               FALSE, 7),
        ('red-masoor-dal', 'ginger',            0.5,   'tsp',   'grated',                FALSE, 8),
        ('red-masoor-dal', 'green chilli',      0.5,   'piece', 'chopped',               FALSE, 9),
        ('red-masoor-dal', 'onion',             30,    'g',     'finely chopped',        FALSE, 10),
        ('red-masoor-dal', 'tomato',            40,    'g',     'chopped',               FALSE, 11),
        ('red-masoor-dal', 'red chilli powder', 0.25,  'tsp',   NULL,                    FALSE, 12),
        ('red-masoor-dal', 'garam masala',      1,     'pinch', NULL,                    FALSE, 13),
        ('red-masoor-dal', 'lemon juice',       1,     'tsp',   NULL,                    FALSE, 14),
        ('red-masoor-dal', 'fresh coriander',   2,     'g',     'chopped',               FALSE, 15),
        -- Palong Shak
        ('palong-shak', 'spinach',          150,   'g',     'washed and roughly chopped', FALSE, 1),
        ('palong-shak', 'mustard oil',      1.5,   'tsp',   NULL,                         FALSE, 2),
        ('palong-shak', 'nigella seeds',    1,     'pinch', NULL,                         FALSE, 3),
        ('palong-shak', 'dried red chilli', 1,     'piece', NULL,                         FALSE, 4),
        ('palong-shak', 'garlic',           2,     'clove', 'thinly sliced',              FALSE, 5),
        ('palong-shak', 'onion',            20,    'g',     'thinly sliced',              FALSE, 6),
        ('palong-shak', 'turmeric powder',  1,     'pinch', NULL,                         FALSE, 7),
        ('palong-shak', 'salt',             0.25,  'tsp',   NULL,                         FALSE, 8),
        ('palong-shak', 'green chilli',     1,     'piece', 'slit',                       FALSE, 9)
     ) AS v (slug, ingredient, quantity, unit, preparation, is_optional, sort_order)
JOIN recipes r ON r.slug = v.slug
JOIN ingredients i ON i.name = v.ingredient;

-- Steps ---------------------------------------------------------------------
INSERT INTO recipe_steps (recipe_id, step_number, instruction)
SELECT r.id, v.step_number, v.instruction
FROM (VALUES
        ('marry-me-chicken', 1, 'Pat the chicken dry, season with salt and pepper, then dust lightly with flour.'),
        ('marry-me-chicken', 2, 'Heat the olive oil in a pan over medium-high heat. Sear the chicken 4 to 5 minutes per side until golden, then move it to a plate.'),
        ('marry-me-chicken', 3, 'Lower the heat to medium. Melt the butter, add the garlic and cook for 30 seconds, then stir in the Italian seasoning and chilli flakes.'),
        ('marry-me-chicken', 4, 'Pour in the chicken stock and scrape up the browned bits. Stir in the cream, sun-dried tomatoes and parmesan, and simmer 2 to 3 minutes until slightly thick.'),
        ('marry-me-chicken', 5, 'Return the chicken to the pan and simmer 8 to 10 minutes, spooning sauce over it, until cooked through (74 C in the centre).'),
        ('marry-me-chicken', 6, 'Scatter the basil on top and serve with rice, pasta or bread.'),
        ('beef-bhuna', 1, 'Wash and drain the beef. Mix it with the ginger and garlic pastes, turmeric, chilli, coriander and cumin powders, salt and 1 tsp of the oil. Marinate for 30 minutes.'),
        ('beef-bhuna', 2, 'Heat the mustard oil until it just smokes, then let it cool for a minute. Fry the bay leaf, cinnamon and cardamom for 30 seconds.'),
        ('beef-bhuna', 3, 'Add the onion and fry on medium heat for 10 to 12 minutes until deep golden.'),
        ('beef-bhuna', 4, 'Add the beef and fry on high heat for 5 minutes. Cover and cook on low for 60 to 75 minutes, adding a splash of the water whenever it sticks, until the beef is tender.'),
        ('beef-bhuna', 5, 'Uncover and keep stirring on medium heat for 10 to 15 minutes until the oil separates and the dark masala clings to the meat.'),
        ('beef-bhuna', 6, 'Add the green chillies and garam masala, cook 2 more minutes, and serve with rice or paratha.'),
        ('red-masoor-dal', 1, 'Rinse the lentils in several changes of water until the water runs clear.'),
        ('red-masoor-dal', 2, 'Boil the lentils with the water, turmeric and salt. Simmer 15 to 20 minutes, skimming off the foam, until soft, then whisk lightly.'),
        ('red-masoor-dal', 3, 'For the tadka, heat the ghee and add the cumin seeds. When they crackle, add the garlic, ginger and green chilli and stir for 30 seconds.'),
        ('red-masoor-dal', 4, 'Add the onion and fry 4 to 5 minutes until golden. Add the tomato and chilli powder and cook 3 to 4 minutes until soft.'),
        ('red-masoor-dal', 5, 'Pour the tadka into the dal and simmer 2 to 3 minutes. Add a little hot water if it is too thick.'),
        ('red-masoor-dal', 6, 'Finish with the garam masala, lemon juice and coriander. Serve with rice or roti.'),
        ('palong-shak', 1, 'Wash the spinach well in several changes of water, drain and chop roughly.'),
        ('palong-shak', 2, 'Heat the mustard oil until it just smokes, then lower the heat. Add the nigella seeds and dried chilli for 20 seconds.'),
        ('palong-shak', 3, 'Add the garlic and onion and fry until the garlic is light golden.'),
        ('palong-shak', 4, 'Add the spinach, turmeric and salt. Toss on high heat for 3 to 4 minutes as it wilts.'),
        ('palong-shak', 5, 'Add the green chilli and cook uncovered 2 to 3 minutes until the water dries up. Serve hot with rice and dal.')
     ) AS v (slug, step_number, instruction)
JOIN recipes r ON r.slug = v.slug;

-- Substitutions (FR8) -------------------------------------------------------
INSERT INTO substitutions (ingredient_id, substitute_id, ratio, note)
SELECT i.id, s.id, v.ratio, v.note
FROM (VALUES
        ('chicken breast', 'chicken thigh', 1,   'Juicier; cook 2 minutes longer.'),
        ('heavy cream',    'cooking cream', 1,   'Slightly thinner sauce; simmer 1 minute longer.'),
        ('mustard oil',    'soybean oil',   1,   'Milder flavour.'),
        ('olive oil',      'soybean oil',   1,   'Neutral flavour.'),
        ('ghee',           'butter',        1,   'Use on lower heat so it does not burn.'),
        ('spinach',        'red amaranth',  1,   'Lal shak; cooks in the same time.'),
        ('ginger paste',   'ginger',        1,   'Grate fresh ginger finely.'),
        ('garlic paste',   'garlic',        1,   'Crush or grate fresh garlic.'),
        ('fresh basil',    'italian seasoning', 0.3, 'Use dried seasoning: about a third of the weight.')
     ) AS v (ingredient, substitute, ratio, note)
JOIN ingredients i ON i.name = v.ingredient
JOIN ingredients s ON s.name = v.substitute;

-- Quantities for 1 and 2 servings -----------------------------------------
CREATE VIEW recipe_quantities_by_servings AS
SELECT r.slug,
       r.title,
       s.servings,
       rq.sort_order,
       i.name AS ingredient,
       rq.quantity * s.servings / r.base_servings AS quantity,
       rq.unit,
       rq.preparation,
       rq.is_optional
FROM recipe_quantities rq
JOIN recipes r ON r.id = rq.recipe_id
JOIN ingredients i ON i.id = rq.ingredient_id
CROSS JOIN (VALUES (1), (2)) AS s (servings);
