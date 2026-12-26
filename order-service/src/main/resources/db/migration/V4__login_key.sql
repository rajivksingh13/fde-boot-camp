-- The key that signs the tokens. One row only. For the training: a real login keeps it in a vault.
CREATE TABLE login_key (
    one         INT PRIMARY KEY CHECK (one = 1),
    id          TEXT  NOT NULL,
    private_key BYTEA NOT NULL,
    public_key  BYTEA NOT NULL
);
