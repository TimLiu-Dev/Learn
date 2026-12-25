import sqlite3
from pathlib import Path

import pytest

from p2_sql import queries as q

DATA = (Path(__file__).parent / "data.sql").read_text()


@pytest.fixture
def run():
    db = sqlite3.connect(":memory:")
    db.executescript(DATA)
    return lambda sql: db.execute(sql).fetchall()


@pytest.mark.parametrize(
    ("query", "expected"),
    [
        (q.q1_repeated_ids, [("o1", 2)]),
        (
            q.q2_newest_versions,
            [("o1", "paid"), ("o2", "paid"), ("o3", "paid"), ("o4", "paid"), ("o5", "cancelled"), ("o6", "paid"), ("o7", "paid")],
        ),
        (q.q3_unknown_customers, [("o6", "c9")]),
        (q.q4_customers_without_paid_orders, [("Initech",), ("Umbrella",)]),
        (q.q5_revenue_per_customer, [("Acme", 18000), ("Globex", 7000), ("Initech", 0), ("Umbrella", 0)]),
        (q.q6_open_balance, [("o2", 5000, 4500), ("o6", 1000, 0), ("o7", 3000, 0)]),
        (q.q7_running_total, [("o2", 5000, 5000), ("o1", 10000, 15000), ("o7", 3000, 18000)]),
        (q.q8_correct_the_report, [("Acme", 15000, 3), ("Globex", 7000, 1)]),
    ],
)
def test_query(run, query, expected):
    assert run(query()) == expected


def test_2_does_not_use_the_view():
    assert "current_orders" not in q.q2_newest_versions()


def test_queries_do_not_depend_on_these_exact_rows(run):
    """The same questions with one more customer and order."""
    db = sqlite3.connect(":memory:")
    db.executescript(DATA)
    db.execute("INSERT INTO customers VALUES ('c5', 'Acme', 'FR')")  # another company with the same name
    db.execute("INSERT INTO orders VALUES ('o8', 'c5', 400, 'paid', '2027-01-09')")
    assert db.execute(q.q5_revenue_per_customer()).fetchall().count(("Acme", 18400)) == 0
    assert sorted(db.execute(q.q5_revenue_per_customer()).fetchall())[:2] == [("Acme", 400), ("Acme", 18000)]
