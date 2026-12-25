from concurrent.futures import ThreadPoolExecutor
from datetime import date

import pytest
from conftest import FakePool
from fastapi.testclient import TestClient

from assistant import api
from assistant.limit import take
from assistant.store import connect

DAY = date(2027, 3, 1)


@pytest.fixture(autouse=True)
def empty(db):
    db.execute("TRUNCATE usage")


def test_counts_to_the_limit(db):
    assert [take(db, 3, DAY) for _ in range(5)] == [True, True, True, False, False]
    assert db.execute("SELECT questions FROM usage").fetchall() == [(3,)]


def test_a_new_day_starts_at_zero(db):
    take(db, 1, DAY)
    assert take(db, 1, DAY) is False and take(db, 1, date(2027, 3, 2)) is True


def test_zero_allows_nothing(db):
    assert take(db, 0, DAY) is False


def test_today_is_the_default(db):
    take(db, 5)
    assert db.execute("SELECT day FROM usage").fetchone() == (date.today(),)


def test_many_servers_at_the_same_time(db):
    def one_server(_):
        with connect() as own:
            return [take(own, 20, DAY) for _ in range(10)]

    with ThreadPoolExecutor(6) as pool:
        assert sum(sum(answers) for answers in pool.map(one_server, range(6))) == 20


def test_the_server_survives_lost_connections(db):
    """A hosted database closes connections. The next question must still work."""
    with TestClient(api.app) as client:
        assert client.get("/health").status_code == 503  # connected, but no pages are loaded
        db.execute("SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE pid <> pg_backend_pid() AND datname = current_database()")
        assert client.get("/health").status_code == 503


def test_the_server_answers_429(db, monkeypatch):
    monkeypatch.setattr(api, "open_pool", FakePool)
    monkeypatch.setattr(api, "QUESTIONS_PER_DAY", 5)
    monkeypatch.setattr(api, "take", lambda connection, limit: limit != 5)
    with TestClient(api.app) as client:
        assert client.post("/ask", json={"text": "When?"}, headers={"Authorization": "Bearer demo-employee"}).status_code == 429
