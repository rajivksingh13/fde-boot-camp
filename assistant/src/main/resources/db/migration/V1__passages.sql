-- One row per section of a document. The column "words" is filled by PostgreSQL and makes the search fast.
CREATE TABLE assistant.passages (
    id       bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    audience text   NOT NULL CHECK (audience IN ('public', 'staff')),
    source   text   NOT NULL,
    title    text   NOT NULL,
    text     text   NOT NULL,
    words    tsvector GENERATED ALWAYS AS (
                 setweight(to_tsvector('english'::regconfig, title), 'A') ||
                 setweight(to_tsvector('english'::regconfig, text), 'B')) STORED
);

CREATE INDEX passages_words ON assistant.passages USING gin (words);
