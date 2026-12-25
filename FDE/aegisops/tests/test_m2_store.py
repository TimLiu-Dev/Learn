import json
import time
from concurrent.futures import ThreadPoolExecutor
from decimal import Decimal

from services.db import connect, tenant_transaction
from services.ingest.store import ingest_event, replay_dlq, upsert_order
from services.ingest.triage import Order


def event(**changes) -> bytes:
    record = {"erp_ref": "A-1", "gross_usd": "$50.00", "fulfillment_state": "paid", "modified_epoch_ms": 2000}
    return json.dumps(record | changes).encode()


def orders(conn):
    return conn.execute("SELECT order_id, amount_usd, status, updated_at_ms FROM orders").fetchall()


def test_event_is_stored(conn, acme):
    assert ingest_event(conn, acme, event()) == {
        "outcome": "stored", "order_id": "A-1", "warnings": ["AMOUNT_CLEANED"],
    }  # fmt: skip
    assert orders(conn) == [
        {"order_id": "A-1", "amount_usd": Decimal("50.00"), "status": "paid", "updated_at_ms": 2000}
    ]


def test_repeated_and_older_events_change_nothing(conn, acme):
    ingest_event(conn, acme, event())
    assert ingest_event(conn, acme, event())["outcome"] == "stale"
    assert (
        ingest_event(conn, acme, event(modified_epoch_ms=1999, fulfillment_state="cancelled"))["outcome"]
        == "stale"
    )
    assert orders(conn)[0]["status"] == "paid"


def test_newer_event_wins(conn, acme):
    ingest_event(conn, acme, event())
    assert (
        ingest_event(conn, acme, event(modified_epoch_ms=2001, fulfillment_state="shipped"))["outcome"]
        == "stored"
    )
    assert orders(conn)[0]["status"] == "shipped"


def test_newest_wins_when_many_workers_write_at_once(database_url, conn, acme):
    def send(ms: int) -> None:
        with connect(database_url) as own:
            ingest_event(own, acme, event(modified_epoch_ms=ms))

    with ThreadPoolExecutor(8) as pool:
        list(pool.map(send, range(1, 41)))
    assert [row["updated_at_ms"] for row in orders(conn)] == [40]


def test_same_order_id_at_two_customers_is_two_orders(conn, acme):
    ingest_event(conn, acme, event())
    ingest_event(conn, acme | {"tenant_id": "globex_health"}, event())
    assert conn.execute("SELECT count(DISTINCT tenant_id) AS n FROM orders").fetchone()["n"] == 2


def test_bad_events_are_kept_for_replay(conn, acme):
    bodies = [
        b"{not json",
        b"\xff\xfe",
        b'"\\u0000"',
        b'{"a": "\x00"}',
        b"[" * 100_000,
        event(gross_usd="?", note="ana@acme.io"),
    ]
    for body in bodies:
        assert ingest_event(conn, acme, body)["outcome"] == "quarantined"
    rows = conn.execute("SELECT * FROM dlq_events ORDER BY id").fetchall()
    assert [r["reason_code"] for r in rows] == [
        "MALFORMED_JSON", "MALFORMED_JSON", "NOT_AN_OBJECT", "MALFORMED_JSON", "MALFORMED_JSON", "INVALID_AMOUNT",
    ]  # fmt: skip
    assert rows[-1]["safe_summary"] == "[EMAIL]"
    assert "ana@acme.io" in rows[-1]["raw_payload"]


def test_the_same_bad_event_is_quarantined_once(conn, acme):
    ingest_event(conn, acme, event(gross_usd="?"))
    ingest_event(conn, acme, event(gross_usd="?"))
    assert conn.execute("SELECT count(*) AS n FROM dlq_events").fetchone()["n"] == 1


def test_replay_succeeds_after_the_mapping_is_fixed(conn, acme):
    wrong = acme | {"field_map": acme["field_map"] | {"order_id": "wrong_name"}}
    ingest_event(conn, wrong, event())
    assert replay_dlq(conn, acme) == {"resolved": 1, "failed": 0, "dead": 0}
    assert len(orders(conn)) == 1
    assert replay_dlq(conn, acme) == {"resolved": 0, "failed": 0, "dead": 0}


def test_hopeless_event_is_given_up_after_three_attempts(conn, acme):
    ingest_event(conn, acme, b"{not json")
    assert replay_dlq(conn, acme) == {"resolved": 0, "failed": 1, "dead": 0}
    assert replay_dlq(conn, acme) == {"resolved": 0, "failed": 0, "dead": 1}
    row = conn.execute("SELECT status, attempts FROM dlq_events").fetchone()
    assert row == {"status": "dead", "attempts": 3}


def test_replay_does_not_overwrite_newer_data(conn, acme):
    wrong = acme | {"field_map": acme["field_map"] | {"order_id": "wrong_name"}}
    ingest_event(conn, wrong, event(modified_epoch_ms=1000, fulfillment_state="cancelled"))
    ingest_event(conn, acme, event(modified_epoch_ms=2000))
    replay_dlq(conn, acme)
    assert orders(conn)[0]["status"] == "paid"


def test_an_older_event_that_waits_for_a_newer_one_loses(database_url, conn, acme):
    """Reading first and writing later fails here: the older event cannot see the newer one yet."""
    newer = Order("A-1", None, Decimal(10), "paid", 2000)
    with connect(database_url) as other, ThreadPoolExecutor(1) as pool:
        with tenant_transaction(other, "acme_logistics"):
            assert upsert_order(other, "acme_logistics", newer)
            older = pool.submit(ingest_event, conn, acme, event(modified_epoch_ms=1000))
            time.sleep(0.5)  # the older event is now waiting for the open transaction
        assert older.result(timeout=10)["outcome"] == "stale"
    assert orders(conn)[0]["updated_at_ms"] == 2000


def test_the_account_is_stored(conn, acme):
    ingest_event(conn, acme, event(**{acme["field_map"]["account_ref"]: "C-1"}))
    assert conn.execute("SELECT account_ref FROM orders").fetchone()["account_ref"] == "C-1"


def test_customers_do_not_touch_each_others_quarantine(conn, acme):
    globex = acme | {"tenant_id": "globex_health"}
    ingest_event(conn, acme, b"{not json")
    ingest_event(conn, globex, b"{not json")
    assert replay_dlq(conn, acme) == {"resolved": 0, "failed": 1, "dead": 0}
    rows = conn.execute("SELECT tenant_id, attempts FROM dlq_events ORDER BY tenant_id").fetchall()
    assert [(r["tenant_id"], r["attempts"]) for r in rows] == [("acme_logistics", 2), ("globex_health", 1)]


def test_a_dead_event_that_is_sent_again_is_new_work(conn, acme):
    ingest_event(conn, acme, b"{not json")
    replay_dlq(conn, acme)
    replay_dlq(conn, acme)
    ingest_event(conn, acme, b"{not json")
    rows = conn.execute("SELECT status FROM dlq_events ORDER BY id").fetchall()
    assert [r["status"] for r in rows] == ["dead", "open"]


def test_replay_skips_events_that_another_worker_holds(database_url, conn, acme):
    ingest_event(conn, acme, b"{not json")
    conn.execute("SET lock_timeout = '1s'")
    with connect(database_url) as other, tenant_transaction(other, "acme_logistics"):
        other.execute("SELECT id FROM dlq_events FOR UPDATE")
        assert replay_dlq(conn, acme) == {"resolved": 0, "failed": 0, "dead": 0}


def test_every_write_uses_the_limited_role(conn, acme):
    """The owner of the tables bypasses row-level security, so always write inside tenant_transaction."""
    for table in ("orders", "dlq_events"):
        conn.execute(f"ALTER TABLE {table} ADD COLUMN writer TEXT DEFAULT current_user")
    ingest_event(conn, acme, event())
    ingest_event(conn, acme, b"{not json")
    for table in ("orders", "dlq_events"):
        assert conn.execute(f"SELECT writer FROM {table}").fetchone()["writer"] == "aegis_app"
