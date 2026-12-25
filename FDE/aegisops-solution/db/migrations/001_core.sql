-- Core schema. Given to you: read it before milestone M2.
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE orders (
    tenant_id     TEXT NOT NULL,
    order_id      TEXT NOT NULL,
    account_ref   TEXT,
    amount_usd    NUMERIC(12, 2) NOT NULL CHECK (amount_usd > 0), -- never a float for money
    status        TEXT NOT NULL CHECK (status IN ('pending', 'paid', 'shipped', 'cancelled')),
    updated_at_ms BIGINT NOT NULL, -- the time in the CUSTOMER's system, used to reject stale updates
    ingested_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (tenant_id, order_id)
);
-- Matches the filter and the sort of the order list (milestone M4).
CREATE INDEX orders_page_idx ON orders (tenant_id, updated_at_ms DESC, order_id DESC);

CREATE TABLE dlq_events (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id     TEXT NOT NULL,
    reason_code   TEXT NOT NULL,
    safe_summary  TEXT NOT NULL,               -- redacted: may go to logs and alerts
    raw_payload   TEXT NOT NULL,               -- personal data: stays in this table, needed for replay
    attempts      INT NOT NULL DEFAULT 1,
    status        TEXT NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'resolved', 'dead')),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX dlq_open_idx ON dlq_events (tenant_id, id) WHERE status = 'open';

CREATE TABLE sync_state (
    tenant_id    TEXT NOT NULL,
    source       TEXT NOT NULL,
    watermark_ms BIGINT NOT NULL,
    PRIMARY KEY (tenant_id, source)
);

CREATE TABLE doc_chunks (
    tenant_id          TEXT NOT NULL,
    chunk_id           TEXT NOT NULL,
    doc_id             TEXT NOT NULL,
    section            TEXT NOT NULL,
    body               TEXT NOT NULL,
    allowed_principals TEXT[] NOT NULL,        -- for example {group:all} or {group:finance,user:ana}
    embedding          vector(384) NOT NULL,
    tsv                tsvector GENERATED ALWAYS AS (to_tsvector('english', section || ' ' || body)) STORED,
    PRIMARY KEY (tenant_id, chunk_id)
);
CREATE INDEX doc_chunks_tsv_idx ON doc_chunks USING gin (tsv);
-- No vector index on purpose: an exact scan of a few thousand chunks is fast and never misses a row.
-- Add HNSW only when you have measured that you need it, and read about hnsw.iterative_scan first.

-- The directory of people, filled from the customer's identity system (SCIM).
CREATE TABLE directory_users (
    tenant_id TEXT NOT NULL,
    user_id   TEXT NOT NULL,
    active    BOOLEAN NOT NULL,
    groups    TEXT[] NOT NULL DEFAULT '{}',
    PRIMARY KEY (tenant_id, user_id)
);

-- Approvals and refunds, used from milestone E3.
CREATE TABLE approvals (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id    TEXT NOT NULL,
    tool_name    TEXT NOT NULL,
    arguments    JSONB NOT NULL,
    requested_by TEXT NOT NULL,
    status       TEXT NOT NULL DEFAULT 'pending'
                 CHECK (status IN ('pending', 'rejected', 'executed')),
    decided_by   TEXT,
    decided_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE refunds (
    tenant_id   TEXT NOT NULL,
    approval_id UUID NOT NULL UNIQUE REFERENCES approvals (id), -- one approval can pay out only once
    order_id    TEXT NOT NULL,
    amount_usd  NUMERIC(12, 2) NOT NULL CHECK (amount_usd > 0)
);

-- The application never works as the table owner, because owners bypass row-level security.
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'aegis_app') THEN
        CREATE ROLE aegis_app NOLOGIN;
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'aegis_readonly') THEN
        CREATE ROLE aegis_readonly NOLOGIN;
    END IF;
END $$;
GRANT aegis_app, aegis_readonly TO CURRENT_USER;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO aegis_app;
