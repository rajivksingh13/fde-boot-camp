-- The official prices. The start values are the same as in the menus of the assistant, see PricesTest there.
-- "sent" is false until Kafka has the change. So a change is never lost, also if Kafka is down.
CREATE TABLE prices (
    brand      text    NOT NULL,
    item       text    NOT NULL,
    price_inr  integer NOT NULL CHECK (price_inr BETWEEN 1 AND 5000),
    version    integer NOT NULL DEFAULT 0,
    sent       boolean NOT NULL DEFAULT true,
    changed_by text,
    request_id text,
    PRIMARY KEY (brand, item)
);

INSERT INTO prices (brand, item, price_inr) VALUES
    ('meera',    'Margherita pizza',      199),
    ('meera',    'Farmhouse pizza',       300),
    ('meera',    'Vegan Garden pizza',    300),
    ('meera',    'Paneer Tikka pizza',    330),
    ('meera',    'Chicken Tikka pizza',   360),
    ('nightowl', 'Farmhouse pizza',       260),
    ('nightowl', 'Midnight Masala pizza', 280),
    ('nightowl', 'Vegan Garden pizza',    300),
    ('nightowl', 'Chicken Tikka pizza',   360);
