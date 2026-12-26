-- Complaints after sorting. The ID is the primary key, so a message that arrives twice is stored once.
CREATE TABLE assistant.complaints (
    id        text        PRIMARY KEY,
    brand     text        NOT NULL,
    customer  text        NOT NULL,
    text      text        NOT NULL,
    urgency   text        NOT NULL CHECK (urgency IN ('URGENT', 'REVIEW', 'NORMAL')),
    sure      integer     CHECK (sure BETWEEN 0 AND 100),
    sorted_by text        NOT NULL,
    sorted_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX complaints_brand ON assistant.complaints (brand, sorted_at DESC);
