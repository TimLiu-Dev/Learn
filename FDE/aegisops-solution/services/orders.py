"""M4: list orders one page at a time."""

from __future__ import annotations

import base64
import binascii
import json
from typing import Any

import psycopg

from services.db import storable, tenant_transaction


class BadCursor(ValueError):
    """Send HTTP 400."""


def encode_cursor(updated_at_ms: int, order_id: str) -> str:
    """Pack the position of the last row into opaque URL-safe text."""
    # >>> your part: M4
    return base64.urlsafe_b64encode(json.dumps([updated_at_ms, order_id]).encode()).decode()
    # <<< end


def decode_cursor(cursor: str) -> tuple[int, str]:
    """The reverse of encode_cursor. A cursor comes from outside: raise BadCursor for anything odd.

    The number must fit into a BIGINT (below 2**63), and the text must be storable().
    """
    # >>> your part: M4
    try:
        updated_at_ms, order_id = json.loads(base64.urlsafe_b64decode(cursor.encode()))
    except (binascii.Error, ValueError, TypeError, RecursionError) as error:
        raise BadCursor("bad cursor") from error
    if type(updated_at_ms) is not int or not 0 <= updated_at_ms < 2**63:
        raise BadCursor("bad cursor")
    if not isinstance(order_id, str) or not storable(order_id):
        raise BadCursor("bad cursor")
    return updated_at_ms, order_id
    # <<< end


def list_orders(
    conn: psycopg.Connection, tenant_id: str, cursor: str | None = None, limit: int = 25
) -> dict[str, Any]:
    """Return {"orders": [...], "next_cursor": text or None}, newest first.

    Sort by updated_at_ms and then order_id, both descending, so equal times keep a fixed order.
    Continue after the cursor by comparing the pair, not with OFFSET. Read limit + 1 rows to learn whether
    another page exists. Keep limit between 1 and 100. Each order has order_id, amount_usd, status, updated_at_ms.
    """
    # >>> your part: M4
    limit = max(1, min(limit, 100))
    after = decode_cursor(cursor) if cursor else None
    with tenant_transaction(conn, tenant_id):
        rows = conn.execute(
            """
            SELECT order_id, amount_usd, status, updated_at_ms FROM orders
            WHERE tenant_id = %(tenant)s
              AND (%(ms)s::bigint IS NULL OR (updated_at_ms, order_id) < (%(ms)s::bigint, %(id)s::text))
            ORDER BY updated_at_ms DESC, order_id DESC
            LIMIT %(limit)s
            """,
            {
                "tenant": tenant_id,
                "ms": after[0] if after else None,
                "id": after[1] if after else None,
                "limit": limit + 1,
            },
        ).fetchall()
    page = rows[:limit]
    more = len(rows) > limit
    return {
        "orders": page,
        "next_cursor": encode_cursor(page[-1]["updated_at_ms"], page[-1]["order_id"]) if more else None,
    }
    # <<< end
