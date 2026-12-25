import asyncio
from decimal import Decimal

import pytest

from p1_python.exercises import (
    Order,
    add_tag,
    customers_over,
    fetch_all,
    newest_per_id,
    read_orders,
    total_by_customer,
)

A1 = Order("A", "acme", Decimal("0.10"), 1)
A2 = Order("A", "acme", Decimal("0.20"), 5)
B1 = Order("B", "globex", Decimal("7.00"), 3)


def test_1_totals_are_exact():
    assert total_by_customer([A1, B1, A2]) == {"acme": Decimal("0.30"), "globex": Decimal("7.00")}
    assert total_by_customer([]) == {}


def test_2_newest_version():
    assert newest_per_id([B1, A2, A1]) == [A2, B1]
    twin = Order("A", "other", Decimal(9), 5)
    assert newest_per_id([A2, twin]) == [A2]


def test_3_comprehension():
    assert customers_over([A1, A2, B1], Decimal("0.15")) == {"acme", "globex"}
    assert customers_over([A1, A2, B1], Decimal(7)) == set()


def test_4_reads_line_by_line(tmp_path):
    file = tmp_path / "orders.jsonl"
    good = '{"order_id": "A", "customer": "acme", "amount": "0.10", "updated_at_ms": 1}'
    file.write_text(f"{good}\n\n{good}\n", encoding="utf-8")
    assert list(read_orders(file)) == [A1, A1]

    file.write_text(f'{good}\n\n{{"order_id": "B"}}\n', encoding="utf-8")
    reader = read_orders(file)
    assert next(reader) == A1  # the good line arrives before the broken line is read
    with pytest.raises(ValueError, match="line 3"):
        next(reader)

    file.write_text(good.replace("0.10", "ten"), encoding="utf-8")
    with pytest.raises(ValueError, match="line 1"):
        list(read_orders(file))


def test_5_no_shared_default():
    assert add_tag("a") == ["a"]
    assert add_tag("b") == ["b"]
    mine = ["x"]
    assert add_tag("y", mine) == ["x", "y"]
    assert mine == ["x"]


def test_6_parallel_but_limited():
    running, most = 0, 0

    async def fetch(item):
        nonlocal running, most
        running += 1
        most = max(most, running)
        await asyncio.sleep(0.02 if item == "a" else 0.005)
        running -= 1
        return item.upper()

    assert asyncio.run(fetch_all(list("abcdef"), fetch, 3)) == list("ABCDEF")
    assert most == 3
