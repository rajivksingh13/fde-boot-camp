-- Two brands share this table. Every passage belongs to exactly one of them.
-- The rows can go, because DocumentLoader fills the table again at every start.
DELETE FROM assistant.passages;
ALTER TABLE assistant.passages ADD COLUMN brand text NOT NULL;
CREATE INDEX passages_brand ON assistant.passages (brand, audience);
