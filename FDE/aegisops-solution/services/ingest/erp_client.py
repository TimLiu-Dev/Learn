"""M3: copy orders from a slow, rate-limited customer API, and continue where the last run stopped."""

from __future__ import annotations

import json
import random
import time
from collections.abc import Callable, Iterator
from typing import Any, Protocol

import psycopg

from services.db import tenant_transaction
from services.ingest.store import quarantine, upsert_order
from services.ingest.triage import Order, Quarantined, triage_order

LOOKBACK_MS = 5 * 60 * 1000


class HttpClient(Protocol):
    """The part of httpx.Client used here, so tests can pass a client for the mock ERP."""

    def get(self, url: str, *, params: dict[str, Any]) -> Any: ...


class ErpUnavailable(Exception):
    """The ERP kept failing. The next scheduled run tries again from the saved watermark."""


def get_with_retry(
    client: HttpClient,
    url: str,
    params: dict[str, Any],
    sleep: Callable[[float], None] = time.sleep,
    max_attempts: int = 5,
    base_s: float = 0.5,
    max_wait_s: float = 30.0,
) -> Any:
    """GET and return the JSON body.

    - 429: wait exactly as long as the Retry-After header says (whole seconds). If that is longer than
      max_wait_s, raise ErpUnavailable at once: never ask earlier than the server allows.
      No header, or a date in it: use the backoff below.
    - 5xx: exponential backoff with full jitter: random between 0 and min(max_wait_s, base_s * 2**attempt).
    - Other 4xx: raise at once with response.raise_for_status(). Retrying will not help.
    - After max_attempts tries: raise ErpUnavailable. Do not sleep after the last try.
    """
    # >>> your part: M3
    for attempt in range(max_attempts):
        response = client.get(url, params=params)
        if response.status_code != 429 and response.status_code < 500:
            response.raise_for_status()
            return response.json()
        if attempt == max_attempts - 1:
            break
        retry_after = response.headers.get("retry-after", "")
        if response.status_code == 429 and retry_after.isdecimal():
            if float(retry_after) > max_wait_s:
                raise ErpUnavailable(f"{url} asks us to wait {retry_after} seconds")
            sleep(float(retry_after))
        else:
            sleep(random.uniform(0, min(max_wait_s, base_s * 2**attempt)))
    raise ErpUnavailable(f"{url} still failing after {max_attempts} attempts")
    # <<< end


def fetch_changed_orders(
    client: HttpClient, since_ms: int, sleep: Callable[[float], None] = time.sleep
) -> Iterator[dict[str, Any]]:
    """Yield raw records changed at or after since_ms, following next_cursor until it is null."""
    # >>> your part: M3
    cursor = None
    while True:
        params: dict[str, Any] = {"since_ms": since_ms}
        if cursor:
            params["cursor"] = cursor
        page = get_with_retry(client, "/orders", params, sleep=sleep)
        yield from page["records"]
        cursor = page["next_cursor"]
        if not cursor:
            return
    # <<< end


def sync_orders(
    conn: psycopg.Connection,
    client: HttpClient,
    tenant: dict[str, Any],
    sleep: Callable[[float], None] = time.sleep,
) -> dict[str, int]:
    """Copy every change since the last run. Return {"read": n, "stored": n, "rejected": n}.

    - Start at the saved watermark minus LOOKBACK_MS (0 on the first run). The overlap catches rows that
      were committed late; upsert_order makes reading them twice harmless.
    - Fetch everything first, then store the orders and the new watermark in ONE transaction. If anything
      fails, the watermark must not move.
    - A record that cannot be used goes to quarantine() as JSON text. It is counted, never lost.
    - The new watermark is the highest updated_at_ms among valid records, and it never goes down.
    """
    # >>> your part: M3
    tenant_id = tenant["tenant_id"]
    with tenant_transaction(conn, tenant_id):
        state = conn.execute(
            "SELECT watermark_ms FROM sync_state WHERE tenant_id = %s AND source = 'erp'", (tenant_id,)
        ).fetchone()
    watermark = state["watermark_ms"] if state else 0

    records = list(fetch_changed_orders(client, max(0, watermark - LOOKBACK_MS), sleep=sleep))
    results = [triage_order(record, tenant["field_map"]) for record in records]
    orders = [result for result in results if isinstance(result, Order)]
    new_watermark = max([watermark, *(order.updated_at_ms for order in orders)])

    with tenant_transaction(conn, tenant_id):
        stored = sum(upsert_order(conn, tenant_id, order) for order in orders)
        for record, result in zip(records, results, strict=True):
            if isinstance(result, Quarantined):
                quarantine(conn, tenant_id, result, json.dumps(record))
        conn.execute(
            """
            INSERT INTO sync_state (tenant_id, source, watermark_ms) VALUES (%s, 'erp', %s)
            ON CONFLICT (tenant_id, source) DO UPDATE
            SET watermark_ms = greatest(sync_state.watermark_ms, EXCLUDED.watermark_ms)
            """,
            (tenant_id, new_watermark),
        )
    return {"read": len(records), "stored": stored, "rejected": len(records) - len(orders)}
    # <<< end
