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
    # TODO M2
    raise NotImplementedError("M2")


def quarantine(conn: psycopg.Connection, tenant_id: str, result: Quarantined, raw_payload: str) -> None:
    """Insert a dlq_events row, unless the same payload is already open (senders retry).

    PostgreSQL text cannot hold the character \\x00, so replace it. Runs inside the caller's transaction.
    """
    # TODO M2
    raise NotImplementedError("M2")


def ingest_event(conn: psycopg.Connection, tenant: dict[str, Any], raw_body: bytes) -> dict[str, Any]:
    """Handle one verified webhook in a single tenant_transaction.

    Return {"outcome": "stored" | "stale", "order_id": ..., "warnings": [...]}
    or     {"outcome": "quarantined", "reason_code": ...} after inserting a dlq_events row.
    A body that is not UTF-8 JSON is quarantined as MALFORMED_JSON. PostgreSQL text cannot hold the
    character \\x00, so replace it in raw_payload.
    """
    # TODO M2
    raise NotImplementedError("M2")


def replay_dlq(conn: psycopg.Connection, tenant: dict[str, Any]) -> dict[str, int]:
    """Try every open quarantined event once more, for example after fixing a field_map.

    A success stores the order and marks the event "resolved". A failure adds 1 to attempts, and at
    MAX_ATTEMPTS the event becomes "dead" so it is never retried forever.
    Lock the rows you work on (FOR UPDATE SKIP LOCKED) so two replays do not share one.
    Return {"resolved": n, "failed": n, "dead": n}, where dead counts events that became dead now.
    """
    # TODO M2
    raise NotImplementedError("M2")


def _triage_text(raw_body: bytes, tenant: dict[str, Any]) -> Order | Quarantined:
    """Parse JSON text and triage it. Given to you."""
    try:
        parsed = json.loads(raw_body)
    except (ValueError, RecursionError):  # bad JSON, bad UTF-8, or brackets nested thousands deep
        return Quarantined("MALFORMED_JSON", "MALFORMED_JSON")
    return triage_order(parsed, tenant["field_map"])
