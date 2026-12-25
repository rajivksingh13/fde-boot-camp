-- UNIQUE (order_id) is the safety net: the same order can never be refunded twice,
-- not even if the AI or an impatient customer asks ten times.
CREATE TABLE refunds (
    id         bigint        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id   text          NOT NULL UNIQUE REFERENCES orders (id),
    amount_inr numeric(8, 2) NOT NULL CHECK (amount_inr > 0),
    status     text          NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    decided_by text,
    created_at timestamptz   NOT NULL DEFAULT now()
);

-- Kiran's party order: late enough for a refund, but too expensive for the assistant.
INSERT INTO orders (id, customer, store, item, status, minutes_late, total_inr, created_at) VALUES
    ('ORD-85', 'kiran', 40, '4 Chicken Tikka', 'DELIVERED', 75, 1440.00, now() - interval '2 days');
