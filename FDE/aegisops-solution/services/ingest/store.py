"""M2: write orders and quarantined events to PostgreSQL safely, however often they are delivered."""

from __future__ import annotations

import json
from typing import Any

import psycopg

from services.db import tenant_transaction
from services.ingest.triage import Order, Quarantined, triage_order

MAX_ATTEMPTS = 3


def upsert_order(conn: psycopg.Connection, tenant_id: str, order: Order) -> bool:
    """Insert or update one order. Return False when a newer or equal version is already stored.

    One SQL statement, no SELECT first: two workers may handle the same order at the same moment.
    Runs inside the caller's transaction.
    """
    # >>> your part: M2
    row = conn.execute(
        """
        INSERT INTO orders (tenant_id, order_id, account_ref, amount_usd, status, updated_at_ms)
        VALUES (%s, %s, %s, %s, %s, %s)
        ON CONFLICT (tenant_id, order_id) DO UPDATE
        SET account_ref = EXCLUDED.account_ref,
            amount_usd = EXCLUDED.amount_usd,
            status = EXCLUDED.status,
            updated_at_ms = EXCLUDED.updated_at_ms,
            ingested_at = now()
        WHERE EXCLUDED.updated_at_ms > orders.updated_at_ms
        RETURNING order_id
        """,
        (tenant_id, order.order_id, order.account_ref, order.amount_usd, order.status, order.updated_at_ms),
    ).fetchone()
    return row is not None
    # <<< end


def quarantine(conn: psycopg.Connection, tenant_id: str, result: Quarantined, raw_payload: str) -> None:
    """Insert a dlq_events row, unless the same payload is already open (senders retry).

    PostgreSQL text cannot hold the character \\x00, so replace it. Runs inside the caller's transaction.
    """
    # >>> your part: M2
    payload = raw_payload.replace("\x00", "\ufffd")
    conn.execute(
        """
        INSERT INTO dlq_events (tenant_id, reason_code, safe_summary, raw_payload)
        SELECT %(tenant)s, %(reason)s, %(summary)s, %(payload)s
        WHERE NOT EXISTS (
            SELECT 1 FROM dlq_events
            WHERE tenant_id = %(tenant)s AND status = 'open' AND raw_payload = %(payload)s
        )
        """,
        {
            "tenant": tenant_id,
            "reason": result.reason_code,
            "summary": result.safe_summary,
            "payload": payload,
        },
    )
    # <<< end


def ingest_event(conn: psycopg.Connection, tenant: dict[str, Any], raw_body: bytes) -> dict[str, Any]:
    """Handle one verified webhook in a single tenant_transaction.

    Return {"outcome": "stored" | "stale", "order_id": ..., "warnings": [...]}
    or     {"outcome": "quarantined", "reason_code": ...} after inserting a dlq_events row.
    A body that is not UTF-8 JSON is quarantined as MALFORMED_JSON. PostgreSQL text cannot hold the
    character \\x00, so replace it in raw_payload.
    """
    # >>> your part: M2
    tenant_id = tenant["tenant_id"]
    result = _triage_text(raw_body, tenant)
    with tenant_transaction(conn, tenant_id):
        if isinstance(result, Quarantined):
            quarantine(conn, tenant_id, result, raw_body.decode("utf-8", errors="replace"))
            return {"outcome": "quarantined", "reason_code": result.reason_code}
        stored = upsert_order(conn, tenant_id, result)
    return {
        "outcome": "stored" if stored else "stale",
        "order_id": result.order_id,
        "warnings": result.warnings,
    }
    # <<< end


def replay_dlq(conn: psycopg.Connection, tenant: dict[str, Any]) -> dict[str, int]:
    """Try every open quarantined event once more, for example after fixing a field_map.

    A success stores the order and marks the event "resolved". A failure adds 1 to attempts, and at
    MAX_ATTEMPTS the event becomes "dead" so it is never retried forever.
    Lock the rows you work on (FOR UPDATE SKIP LOCKED) so two replays do not share one.
    Return {"resolved": n, "failed": n, "dead": n}, where dead counts events that became dead now.
    """
    # >>> your part: M2
    counts = {"resolved": 0, "failed": 0, "dead": 0}
    tenant_id = tenant["tenant_id"]
    with tenant_transaction(conn, tenant_id):
        events = conn.execute(
            """
            SELECT id, raw_payload, attempts FROM dlq_events
            WHERE tenant_id = %s AND status = 'open' ORDER BY id FOR UPDATE SKIP LOCKED
            """,
            (tenant_id,),
        ).fetchall()
        for event in events:
            result = _triage_text(event["raw_payload"].encode(), tenant)
            if isinstance(result, Order):
                upsert_order(conn, tenant_id, result)
                outcome, status = "resolved", "resolved"
            elif event["attempts"] + 1 >= MAX_ATTEMPTS:
                outcome, status = "dead", "dead"
            else:
                outcome, status = "failed", "open"
            counts[outcome] += 1
            conn.execute(
                "UPDATE dlq_events SET status = %s, attempts = attempts + 1 WHERE tenant_id = %s AND id = %s",
                (status, tenant_id, event["id"]),
            )
    return counts
    # <<< end


def _triage_text(raw_body: bytes, tenant: dict[str, Any]) -> Order | Quarantined:
    """Parse JSON text and triage it. Given to you."""
    try:
        parsed = json.loads(raw_body)
    except (ValueError, RecursionError):  # bad JSON, bad UTF-8, or brackets nested thousands deep
        return Quarantined("MALFORMED_JSON", "MALFORMED_JSON")
    return triage_order(parsed, tenant["field_map"])
