import psycopg
import pytest

from services.db import tenant_transaction
from services.rag_mcp.text2sql_guard import UnsafeSql, check_sql, run_report


@pytest.mark.parametrize(
    ("sql", "ending"),
    [
        ("SELECT status, count(*), sum(amount_usd) FROM orders GROUP BY status", "LIMIT 100"),
        ("SELECT order_id FROM orders LIMIT 5", "LIMIT 5"),
        ("SELECT order_id FROM orders LIMIT 5000;", "LIMIT 100"),
        ("SELECT order_id FROM orders LIMIT ALL", "LIMIT 100"),
        ("WITH big AS (SELECT * FROM orders WHERE amount_usd > 10) SELECT count(*) FROM big", "LIMIT 100"),
        (
            "SELECT order_id FROM orders o WHERE amount_usd > (SELECT avg(amount_usd) FROM orders)",
            "LIMIT 100",
        ),
        ("SELECT 'DROP TABLE orders; --' AS note FROM orders", "LIMIT 100"),
    ],
)
def test_normal_reports_are_allowed(sql, ending):
    assert check_sql(sql).endswith(ending)


@pytest.mark.parametrize(
    "sql",
    [
        "",
        "SELEC order_id FROM orders",
        "DELETE FROM orders",
        "DROP TABLE orders",
        "SELECT 1 FROM orders; DELETE FROM orders",
        "SELECT * FROM orders UNION SELECT * FROM secrets",
        "SELECT order_id FROM orders UNION SELECT status FROM orders",
        "SELECT * FROM orders, secrets",
        'SELECT * FROM "secrets"',
        "SELECT * FROM orders WHERE EXISTS (SELECT 1 FROM approvals)",
        "SELECT * FROM pg_catalog.pg_user",
        "SELECT * FROM other.orders",
        "SELECT /* hi */ pg_read_file('/etc/passwd') FROM orders",
        "SELECT pg_sleep(60) FROM orders",
        "SELECT set_config('app.tenant_id', 'globex_health', true) FROM orders",
        "SELECT * FROM generate_series(1, 1000000000)",
        "WITH gone AS (DELETE FROM orders RETURNING *) SELECT * FROM gone",
        "SELECT * INTO copy FROM orders",
        "SELECT * FROM orders FOR UPDATE",
        "SET ROLE postgres",
        "COPY orders TO '/tmp/x'",
        "EXPLAIN ANALYZE DELETE FROM orders",
    ],
)
def test_everything_else_is_refused(sql):
    with pytest.raises(UnsafeSql):
        check_sql(sql)


def test_or_true_shows_only_this_tenant(conn, add_order):
    """The old text check let this through. Now the database decides what is visible."""
    add_order("OURS")
    add_order("THEIRS", tenant="globex_health")
    rows = run_report(
        conn, "acme_logistics", "SELECT order_id FROM orders WHERE tenant_id = 'globex_health' OR 1 = 1"
    )
    assert rows == [{"order_id": "OURS"}]


def test_database_errors_become_short_messages(conn):
    with pytest.raises(UnsafeSql, match="colour"):
        run_report(conn, "acme_logistics", "SELECT colour FROM orders")


def test_the_role_protects_us_even_when_the_check_fails(conn, add_order):
    add_order("OURS")
    for sql in ("DELETE FROM orders", "SELECT * FROM approvals"):
        with (
            pytest.raises(psycopg.errors.InsufficientPrivilege),
            tenant_transaction(conn, "acme_logistics", role="aegis_readonly"),
        ):
            conn.execute(sql)


def test_reports_run_read_only_with_a_time_limit(conn, monkeypatch):
    import services.rag_mcp.text2sql_guard as guard

    monkeypatch.setattr(guard, "check_sql", lambda sql: sql)
    settings = "SELECT current_setting('transaction_read_only') AS ro, current_setting('statement_timeout') AS t, current_user AS who"
    assert guard.run_report(conn, "acme_logistics", settings) == [
        {"ro": "on", "t": "3s", "who": "aegis_readonly"}
    ]


@pytest.mark.parametrize("role", ["aegis_readonly", "aegis_app"])
def test_the_role_cannot_change_its_tenant_or_its_role(conn, add_order, role):
    """set_config works inside a plain SELECT, even in a read-only transaction."""
    add_order("THEIRS", tenant="globex_health")
    for sql in (
        "SELECT set_config('app.tenant_id', 'globex_health', true), (SELECT count(*) FROM orders)",
        "SELECT set_config('role', 'aegis_app', true)",
    ):
        with (
            pytest.raises(psycopg.errors.InsufficientPrivilege),
            tenant_transaction(conn, "acme_logistics", role=role),
        ):
            conn.execute(sql)


@pytest.mark.parametrize(
    "sql",
    [
        "SELECT sum(status) FROM orders",
        "SELECT 1 / 0 FROM orders",
        "SELECT order_id FROM orders WHERE amount_usd = 'abc'",
        "SELECT order_id, count(*) FROM orders GROUP BY status",
    ],
)
def test_common_mistakes_of_a_model_are_explained(conn, add_order, sql):
    add_order("O-1")
    with pytest.raises(UnsafeSql):
        run_report(conn, "acme_logistics", sql)


def test_the_role_reads_orders_and_nothing_else(conn):
    for table in ("dlq_events", "sync_state", "doc_chunks", "directory_users", "approvals", "refunds"):
        with (
            pytest.raises(psycopg.errors.InsufficientPrivilege),
            tenant_transaction(conn, "acme_logistics", role="aegis_readonly"),
        ):
            conn.execute(f"SELECT * FROM {table}")
