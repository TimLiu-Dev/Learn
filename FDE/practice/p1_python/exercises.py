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
    # TODO 1
    raise NotImplementedError("1")


def newest_per_id(orders: Iterable[Order]) -> list[Order]:
    """Keep only the newest version of each order_id, sorted by order_id. On equal times keep the first one."""
    # TODO 2
    raise NotImplementedError("2")


def customers_over(orders: Iterable[Order], limit: Decimal) -> set[str]:
    """Customers with at least one single order above the limit. Write it as one comprehension. [filter + map + toSet]"""
    # TODO 3
    raise NotImplementedError("3")


def read_orders(path: Path) -> Iterator[Order]:
    """Read a JSON Lines file one line at a time with yield. [sequence { yield(...) }]

    A file can be larger than memory, so do not read it all at once. Skip blank lines. When a line is broken, raise
    ValueError("line 3: ...") with its number, counted from 1. Amounts are text in the file: keep them exact.
    """
    # TODO 4
    raise NotImplementedError("4")


def add_tag(tag: str, tags: list[str] | None = None) -> list[str]:
    """Return a NEW list with the tag at the end.

    In Python a default value is created once and shared by all calls, so "tags: list = []" is a famous bug.
    """
    # TODO 5
    raise NotImplementedError("5")


async def fetch_all[T](ids: list[str], fetch: Callable[[str], Awaitable[T]], limit: int) -> list[T]:
    """Call fetch for every id, at most `limit` at the same time. Results in the order of ids.

    [coroutineScope + async + Semaphore]. Use asyncio.Semaphore and asyncio.gather.
    """
    # TODO 6
    raise NotImplementedError("6")
