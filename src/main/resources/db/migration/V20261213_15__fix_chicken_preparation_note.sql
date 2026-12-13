-- "about 1 breast" read wrongly once the recipe was scaled to 2 servings.
UPDATE recipe_quantities
SET preparation = 'boneless'
WHERE preparation = 'boneless, about 1 breast';
