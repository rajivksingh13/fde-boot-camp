-- Every order belongs to one brand, so that a manager sees only the refunds of the own brand.
-- Store 40 belongs to Night Owl Pizza. All other stores in the sample data belong to Meera's Pizza.
ALTER TABLE orders ADD COLUMN brand text;
UPDATE orders SET brand = CASE WHEN store = 40 THEN 'nightowl' ELSE 'meera' END;
ALTER TABLE orders ALTER COLUMN brand SET NOT NULL;
