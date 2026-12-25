import hashlib
import sys
from contextlib import contextmanager
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]
sys.path[:0] = [str(ROOT), str(ROOT / "evals")]

from assistant.chunk import Chunk, Page  # noqa: E402
from assistant.embed import SIZE  # noqa: E402


def fake_embed(text: str) -> list[float]:
    """Counts words in fixed places. It knows nothing about meaning, but it is fast and always gives the same result."""
    vector = [0.001] * SIZE
    for word in text.lower().replace(".", " ").replace("?", " ").split():
        vector[int(hashlib.md5(word.encode()).hexdigest(), 16) % SIZE] += 1
    return vector


def make_chunk(id: str, text: str, groups=("all",), status="current", heading="Page > Part") -> Chunk:
    return Chunk(id, id.split("#")[0], heading, text, "2026-01-01", groups, status)


def make_page(body: str, name="p.md") -> Page:
    return Page(name, "Title", "2026-01-01", ("all",), "current", body)


class FakePool:
    """For tests of the server that need no database."""

    def close(self):
        pass

    @contextmanager
    def connection(self):
        yield None


@pytest.fixture(scope="session")
def server(tmp_path_factory):
    import pgserver

    return pgserver.get_server(tmp_path_factory.mktemp("pg")).get_uri()


@pytest.fixture
def db(server, monkeypatch):
    from assistant.store import connect

    monkeypatch.setenv("DATABASE_URL", server)
    connection = connect()
    connection.execute("TRUNCATE chunks")
    yield connection
    connection.close()
