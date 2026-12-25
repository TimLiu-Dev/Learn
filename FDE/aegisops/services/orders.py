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
    # TODO M4
    raise NotImplementedError("M4")


def decode_cursor(cursor: str) -> tuple[int, str]:
    """The reverse of encode_cursor. A cursor comes from outside: raise BadCursor for anything odd.

    The number must fit into a BIGINT (below 2**63), and the text must be storable().
    """
    # TODO M4
    raise NotImplementedError("M4")


def list_orders(
    conn: psycopg.Connection, tenant_id: str, cursor: str | None = None, limit: int = 25
) -> dict[str, Any]:
    """Return {"orders": [...], "next_cursor": text or None}, newest first.

    Sort by updated_at_ms and then order_id, both descending, so equal times keep a fixed order.
    Continue after the cursor by comparing the pair, not with OFFSET. Read limit + 1 rows to learn whether
    another page exists. Keep limit between 1 and 100. Each order has order_id, amount_usd, status, updated_at_ms.
    """
    # TODO M4
    raise NotImplementedError("M4")
