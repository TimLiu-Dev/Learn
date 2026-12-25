"""Database helpers. Given to you."""

from __future__ import annotations

from collections.abc import Iterator
from contextlib import contextmanager
from pathlib import Path

import psycopg
from psycopg import sql
from psycopg.rows import dict_row

MIGRATIONS = Path(__file__).resolve().parents[1] / "db" / "migrations"


def connect(database_url: str) -> psycopg.Connection:
    return psycopg.connect(database_url, row_factory=dict_row, autocommit=True)


def migrate(conn: psycopg.Connection) -> None:
    """Run each migration file once, in order."""
    conn.execute("CREATE TABLE IF NOT EXISTS schema_migrations (name TEXT PRIMARY KEY)")
    done = {row["name"] for row in conn.execute("SELECT name FROM schema_migrations")}
    for path in sorted(MIGRATIONS.glob("*.sql")):
        if path.name not in done:
            with conn.transaction():
                conn.execute(path.read_text())
                conn.execute("INSERT INTO schema_migrations VALUES (%s)", (path.name,))


def storable(text: str) -> bool:
    """PostgreSQL text cannot hold the character \\x00 or half of an emoji, but JSON from outside can contain both."""
    try:
        text.encode()
    except UnicodeEncodeError:
        return False
    return "\x00" not in text


@contextmanager
def tenant_transaction(
    conn: psycopg.Connection, tenant_id: str, role: str = "aegis_app"
) -> Iterator[psycopg.Connection]:
    """One transaction as a limited role with the tenant fixed by the server.

    Both settings are LOCAL: they disappear when the transaction ends, so a pooled connection
    can never carry one customer's tenant into the next request.
    """
    with conn.transaction():
        conn.execute("SELECT set_config('app.tenant_id', %s, true)", (tenant_id,))
        # After this line the limited role is in charge, and from milestone E2 it can no longer change the tenant.
        conn.execute(sql.SQL("SET LOCAL ROLE {}").format(sql.Identifier(role)))
        yield conn
