-- 001_init: accounts, transfers and the idempotency-key table.
-- STRICT tables reject a value of the wrong type (a REAL in an INTEGER column) instead of storing it.
CREATE TABLE accounts (
    id       INTEGER PRIMARY KEY,
    owner    TEXT    NOT NULL,
    currency TEXT    NOT NULL CHECK (length(currency) = 3),
    balance  INTEGER NOT NULL CHECK (balance >= 0)          -- minor units (cents); the last line of defence
) STRICT;

CREATE TABLE transfers (
    id         INTEGER PRIMARY KEY,                         -- grows with every insert: the keyset cursor
    from_id    INTEGER NOT NULL REFERENCES accounts (id),
    to_id      INTEGER NOT NULL REFERENCES accounts (id),
    amount     INTEGER NOT NULL CHECK (amount > 0),
    currency   TEXT    NOT NULL,
    created_at TEXT    NOT NULL,                            -- ISO-8601 UTC instant
    CHECK (from_id <> to_id)
) STRICT;

-- "Transfers of account 7, newest first" walks one of these backwards.
CREATE INDEX transfers_by_from ON transfers (from_id, id);
CREATE INDEX transfers_by_to   ON transfers (to_id, id);

CREATE TABLE idempotency_keys (
    key         TEXT    PRIMARY KEY,
    fingerprint TEXT    NOT NULL,                           -- what the request asked for
    transfer_id INTEGER NOT NULL REFERENCES transfers (id)  -- what we did about it
) STRICT;
