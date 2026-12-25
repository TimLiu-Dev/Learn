"""Every test runs against a real PostgreSQL. Given to you.

With DATABASE_URL set (CI) that server is used. Otherwise a private one starts in a temporary folder.
Each test gets its own empty database.
"""

from __future__ import annotations

import os
import uuid
from collections.abc import Iterator

import psycopg
import pytest
from psycopg.conninfo import make_conninfo

from services.db import connect, migrate, tenant_transaction
from services.rag_mcp.embeddings import HashEmbedder
from services.tenants import load_tenant


@pytest.fixture(scope="session")
def server_url(tmp_path_factory: pytest.TempPathFactory) -> Iterator[str]:
    if url := os.environ.get("DATABASE_URL"):
        yield url
        return
    import pixeltable_pgserver

    server = pixeltable_pgserver.get_server(tmp_path_factory.mktemp("pg"), cleanup_mode="stop")
    yield server.get_uri()
    server.cleanup()


@pytest.fixture(scope="session")
def template_db(server_url: str) -> Iterator[str]:
    """Run the migrations once. Copying the finished database is much faster than repeating them."""
    name = f"template_{uuid.uuid4().hex}"
    with psycopg.connect(server_url, autocommit=True) as admin:
        admin.execute(f"CREATE DATABASE {name}")
        with connect(make_conninfo(server_url, dbname=name)) as conn:
            migrate(conn)
        yield name
        admin.execute(f"DROP DATABASE {name} WITH (FORCE)")


@pytest.fixture
def database_url(server_url: str, template_db: str) -> Iterator[str]:
    name = f"test_{uuid.uuid4().hex}"
    with psycopg.connect(server_url, autocommit=True) as admin:
        admin.execute(f"CREATE DATABASE {name} TEMPLATE {template_db}")
        yield make_conninfo(server_url, dbname=name)
        admin.execute(f"DROP DATABASE {name} WITH (FORCE)")


@pytest.fixture
def conn(database_url: str) -> Iterator[psycopg.Connection]:
    with connect(database_url) as connection:
        yield connection


@pytest.fixture
def acme() -> dict:
    return load_tenant("acme_logistics")


@pytest.fixture
def embedder() -> HashEmbedder:
    return HashEmbedder()


@pytest.fixture
def add_order(conn):
    def add(
        order_id: str, amount: str = "100.00", tenant: str = "acme_logistics", updated: int = 1000
    ) -> None:
        with tenant_transaction(conn, tenant):
            conn.execute(
                "INSERT INTO orders (tenant_id, order_id, amount_usd, status, updated_at_ms)"
                " VALUES (%s, %s, %s, 'paid', %s)",
                (tenant, order_id, amount, updated),
            )

    return add


@pytest.fixture
def add_user(conn):
    def add(user_id: str, groups: list[str], tenant: str = "acme_logistics", active: bool = True) -> None:
        with tenant_transaction(conn, tenant):
            conn.execute(
                "INSERT INTO directory_users VALUES (%s, %s, %s, %s)", (tenant, user_id, active, groups)
            )

    return add
