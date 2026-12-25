import httpx
import pytest
from fastapi.testclient import TestClient

from devtools.mock_erp import create_app
from services.ingest import erp_client
from services.ingest.erp_client import LOOKBACK_MS, ErpUnavailable, get_with_retry, sync_orders

START = 1_790_000_000_000


def record(n: int, ms: int, **changes) -> dict:
    return {
        "erp_ref": f"O-{n}",
        "gross_usd": 10,
        "fulfillment_state": "paid",
        "modified_epoch_ms": ms,
    } | changes


def watermark(conn) -> int | None:
    row = conn.execute("SELECT watermark_ms FROM sync_state").fetchone()
    return row and row["watermark_ms"]


def test_all_pages_are_read_and_the_watermark_is_saved(conn, acme):
    client = TestClient(create_app([record(n, START + n) for n in range(8)]))
    assert sync_orders(conn, client, acme) == {"read": 8, "stored": 8, "rejected": 0}
    assert watermark(conn) == START + 7


def test_second_run_starts_before_the_watermark_and_catches_late_rows(conn, acme):
    app = create_app([record(1, START)])
    client = TestClient(app)
    sync_orders(conn, client, acme)
    app.state.records.append(record(2, START - 60_000))  # committed late with an older time
    assert sync_orders(conn, client, acme) == {"read": 2, "stored": 1, "rejected": 0}
    assert app.state.requests[-1]["since_ms"] == START - LOOKBACK_MS
    assert watermark(conn) == START


def test_waits_as_told_by_the_server(monkeypatch):
    waits = []
    app = create_app([], failures=[(429, "2"), (429, "7")])
    assert get_with_retry(TestClient(app), "/orders", {}, sleep=waits.append) == {
        "records": [],
        "next_cursor": None,
    }
    assert waits == [2, 7]


def test_backoff_grows_has_jitter_and_a_ceiling(monkeypatch):
    limits, waits = [], []
    monkeypatch.setattr(erp_client.random, "uniform", lambda low, high: limits.append((low, high)) or high)
    app = create_app([], failures=[503] * 5)
    get_with_retry(TestClient(app), "/orders", {}, sleep=waits.append, max_attempts=6, base_s=1, max_wait_s=6)
    assert limits == [(0, 1), (0, 2), (0, 4), (0, 6), (0, 6)]
    assert waits == [1, 2, 4, 6, 6]


def test_gives_up_without_a_last_sleep():
    waits = []
    with pytest.raises(ErpUnavailable):
        get_with_retry(
            TestClient(create_app([], failures=[500] * 9)), "/orders", {}, sleep=waits.append, max_attempts=3
        )
    assert len(waits) == 2


def test_client_mistakes_are_not_retried():
    app = create_app([], failures=[403])
    with pytest.raises(Exception) as error:
        get_with_retry(TestClient(app), "/orders", {}, sleep=lambda s: pytest.fail("must not wait"))
    assert not isinstance(error.value, ErpUnavailable)
    assert len(app.state.requests) == 1


def test_failure_in_the_middle_does_not_move_the_watermark(conn, acme):
    app = create_app([record(n, START + n) for n in range(5)])
    client = TestClient(app)

    class FailsOnSecondPage:
        def get(self, url, *, params):
            if "cursor" in params:
                return httpx.Response(500, request=httpx.Request("GET", "http://erp/orders"))
            return client.get(url, params=params)

    with pytest.raises(ErpUnavailable):
        sync_orders(conn, FailsOnSecondPage(), acme, sleep=lambda s: None)
    assert watermark(conn) is None
    assert sync_orders(conn, client, acme)["stored"] == 5


def test_bad_records_are_quarantined_and_do_not_block_the_rest(conn, acme):
    client = TestClient(create_app([record(1, START), record(2, START + 1, gross_usd="?")]))
    assert sync_orders(conn, client, acme) == {"read": 2, "stored": 1, "rejected": 1}
    sync_orders(conn, client, acme)  # reads the bad one again because of the lookback
    assert conn.execute("SELECT count(*) AS n FROM dlq_events").fetchone()["n"] == 1


def test_the_watermark_never_goes_down(conn, acme):
    app = create_app([record(1, START)])
    sync_orders(conn, TestClient(app), acme)
    app.state.records = [record(2, START - 1000)]
    sync_orders(conn, TestClient(app), acme)
    assert watermark(conn) == START


def test_every_customer_has_its_own_watermark(conn, acme):
    app = create_app([record(1, START)])
    sync_orders(conn, TestClient(app), acme)
    assert sync_orders(conn, TestClient(app), acme | {"tenant_id": "globex_health"})["stored"] == 1
    assert app.state.requests[-1]["since_ms"] == 0


@pytest.mark.parametrize("header", [None, "Wed, 21 Oct 2026 07:28:00 GMT"])
def test_429_without_seconds_uses_the_backoff(monkeypatch, header):
    waits = []
    monkeypatch.setattr(erp_client.random, "uniform", lambda low, high: high)
    app = create_app([], failures=[(429, header)])
    get_with_retry(TestClient(app), "/orders", {}, sleep=waits.append, base_s=1)
    assert waits == [1]


def test_a_very_long_wait_is_left_to_the_next_run():
    app = create_app([], failures=[(429, "3600")])
    with pytest.raises(ErpUnavailable):
        get_with_retry(TestClient(app), "/orders", {}, sleep=lambda s: pytest.fail("must not wait"))
    assert len(app.state.requests) == 1
