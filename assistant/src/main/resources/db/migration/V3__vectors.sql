-- Search by meaning: each passage as a list of 768 numbers. Similar meaning, similar numbers.
-- The key is the content itself. An unchanged passage keeps its vector, so a restart costs nothing.
CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public;

CREATE TABLE assistant.vectors (
    model        text NOT NULL,
    content_hash text NOT NULL,
    embedding    public.vector(768) NOT NULL,
    PRIMARY KEY (model, content_hash)
);

ALTER TABLE assistant.passages
    ADD COLUMN content_hash text GENERATED ALWAYS AS (md5(title || ': ' || text)) STORED;
