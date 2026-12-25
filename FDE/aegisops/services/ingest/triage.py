"""M1: sort one messy customer record into "accepted" or "quarantined", without crashing."""

from __future__ import annotations

import re
from dataclasses import dataclass, field
from decimal import Decimal, InvalidOperation
from typing import Any

from services.db import storable

YEAR_2100_MS = 4_102_444_800_000
STATUSES = {"pending", "paid", "shipped", "cancelled"}
EMAIL = re.compile(r"[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}", re.IGNORECASE)
SSN = re.compile(r"\b\d{3}-\d{2}-\d{4}\b")


@dataclass(frozen=True)
class Order:
    order_id: str
    account_ref: str | None
    amount_usd: Decimal
    status: str
    updated_at_ms: int
    warnings: list[str] = field(default_factory=list)


@dataclass(frozen=True)
class Quarantined:
    reason_code: str
    safe_summary: str


def redact(text: str) -> str:
    """Replace emails with [EMAIL] and US social security numbers with [SSN]."""
    # TODO M1
    raise NotImplementedError("M1")


def parse_amount(value: Any) -> tuple[Decimal | None, bool]:
    """Return (amount, was_cleaned). The amount is None when the value is unusable.

    Accept ints, floats and strings such as " $1,240.50 " (cleaned: True). Reject booleans, NaN,
    infinity, zero, negatives and anything that needs more than 2 decimals or 10 digits before the point.
    A comma is allowed only before groups of three digits. "99,90" is a European 99.90: reject it, do not guess 9990.
    Build the Decimal from text: Decimal(0.1) is not 0.1.
    """
    # TODO M1
    raise NotImplementedError("M1")


def triage_order(raw: Any, field_map: dict[str, str]) -> Order | Quarantined:
    """Map the customer's field names to ours and check every value.

    field_map maps our name to theirs, for example {"order_id": "erp_ref"}. Check in this order:
    - not a JSON object              -> Quarantined("NOT_AN_OBJECT")
    - order_id not a non-empty text, or not storable() -> Quarantined("MISSING_ORDER_ID"). Remove outer spaces.
    - amount unusable                -> Quarantined("INVALID_AMOUNT")
    - status unknown                 -> Quarantined("UNKNOWN_STATUS"). Missing or blank means "pending"
                                        with the warning "STATUS_DEFAULTED". Ignore upper/lower case.
    - updated_at_ms not an int from 1 to YEAR_2100_MS -> Quarantined("INVALID_TIMESTAMP"). Do not invent a
                                        time: it decides which update wins. A huge one is often in microseconds.
    account_ref is optional, in the record and in field_map: use None unless it is a storable() text.
    A cleaned amount adds the warning "AMOUNT_CLEANED". The safe_summary is the redacted "note" of the
    record, or the reason code when there is no storable() note. It must never contain other raw fields.
    """
    # TODO M1
    raise NotImplementedError("M1")
