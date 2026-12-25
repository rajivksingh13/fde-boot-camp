CREATE TABLE orders (
    id           text          PRIMARY KEY,
    customer     text          NOT NULL,
    store        integer       NOT NULL,
    item         text          NOT NULL,
    status       text          NOT NULL CHECK (status IN ('PLACED', 'BAKING', 'ON_THE_WAY', 'DELIVERED')),
    minutes_late integer       NOT NULL DEFAULT 0 CHECK (minutes_late >= 0),
    total_inr    numeric(8, 2) NOT NULL,
    created_at   timestamptz   NOT NULL DEFAULT now()
);

CREATE INDEX orders_by_customer ON orders (customer, created_at DESC);

-- Sample data: Asha is waiting for ORD-77. ORD-91 belongs to another customer.
INSERT INTO orders (id, customer, store, item, status, minutes_late, total_inr, created_at) VALUES
    ('ORD-60', 'asha',  12, '1 Margherita',             'DELIVERED',  0,  199.00, now() - interval '7 days'),
    ('ORD-77', 'asha',  12, '1 Farmhouse',              'ON_THE_WAY', 60, 300.00, now() - interval '90 minutes'),
    ('ORD-91', 'kiran', 40, '2 Vegan Garden, 1 Cola',   'BAKING',     0,  640.00, now() - interval '20 minutes');
