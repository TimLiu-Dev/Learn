"""Python for a Kotlin developer. The Kotlin word for each idea is in brackets."""

from __future__ import annotations

import asyncio
import json
from collections.abc import Awaitable, Callable, Iterable, Iterator
from dataclasses import dataclass
from decimal import Decimal
from pathlib import Path


@dataclass(frozen=True)  # [data class with val fields]
class Order:
    order_id: str
    customer: str
    amount: Decimal
    updated_at_ms: int


def total_by_customer(orders: Iterable[Order]) -> dict[str, Decimal]:
    """Add up the amounts per customer. [groupBy + sumOf]"""
    # >>> your part: 1
    totals: dict[str, Decimal] = {}
    for order in orders:
        totals[order.customer] = totals.get(order.customer, Decimal(0)) + order.amount
    return totals
    # <<< end


def newest_per_id(orders: Iterable[Order]) -> list[Order]:
    """Keep only the newest version of each order_id, sorted by order_id. On equal times keep the first one."""
    # >>> your part: 2
    newest: dict[str, Order] = {}
    for order in orders:
        known = newest.get(order.order_id)
        if known is None or order.updated_at_ms > known.updated_at_ms:
            newest[order.order_id] = order
    return sorted(newest.values(), key=lambda order: order.order_id)
    # <<< end


def customers_over(orders: Iterable[Order], limit: Decimal) -> set[str]:
    """Customers with at least one single order above the limit. Write it as one comprehension. [filter + map + toSet]"""
    # >>> your part: 3
    return {order.customer for order in orders if order.amount > limit}
    # <<< end


def read_orders(path: Path) -> Iterator[Order]:
    """Read a JSON Lines file one line at a time with yield. [sequence { yield(...) }]

    A file can be larger than memory, so do not read it all at once. Skip blank lines. When a line is broken, raise
    ValueError("line 3: ...") with its number, counted from 1. Amounts are text in the file: keep them exact.
    """
    # >>> your part: 4
    with path.open(encoding="utf-8") as file:
        for number, line in enumerate(file, 1):
            if not line.strip():
                continue
            try:
                raw = json.loads(line)
                yield Order(raw["order_id"], raw["customer"], Decimal(raw["amount"]), raw["updated_at_ms"])
            except (ValueError, KeyError, ArithmeticError) as error:
                raise ValueError(f"line {number}: {error!r}") from error
    # <<< end


def add_tag(tag: str, tags: list[str] | None = None) -> list[str]:
    """Return a NEW list with the tag at the end.

    In Python a default value is created once and shared by all calls, so "tags: list = []" is a famous bug.
    """
    # >>> your part: 5
    return [*(tags or []), tag]
    # <<< end


async def fetch_all[T](ids: list[str], fetch: Callable[[str], Awaitable[T]], limit: int) -> list[T]:
    """Call fetch for every id, at most `limit` at the same time. Results in the order of ids.

    [coroutineScope + async + Semaphore]. Use asyncio.Semaphore and asyncio.gather.
    """
    # >>> your part: 6
    gate = asyncio.Semaphore(limit)

    async def one(item: str) -> T:
        async with gate:
            return await fetch(item)

    return await asyncio.gather(*(one(item) for item in ids))
    # <<< end
