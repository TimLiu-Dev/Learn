import psycopg
import pytest

from services.db import tenant_transaction
from services.rag_mcp.index_docs import index_all
from services.rag_mcp.retrieval import hybrid_search

TABLES = ["orders", "dlq_events", "sync_state", "doc_chunks", "directory_users", "approvals", "refunds"]


@pytest.mark.parametrize("table", TABLES)
def test_row_level_security_is_on_and_forced(conn, table):
    row = conn.execute(
        "SELECT relrowsecurity, relforcerowsecurity FROM pg_class WHERE relname = %s", (table,)
    ).fetchone()
    assert row == {"relrowsecurity": True, "relforcerowsecurity": True}


def test_a_query_without_a_where_clause_sees_one_tenant(conn, add_order):
    add_order("OURS")
    add_order("THEIRS", tenant="globex_health")
    with tenant_transaction(conn, "acme_logistics"):
        assert conn.execute("SELECT order_id FROM orders").fetchall() == [{"order_id": "OURS"}]


def test_without_a_tenant_nothing_is_visible(conn, add_order):
    add_order("OURS")
    with conn.transaction():
        conn.execute("SET LOCAL ROLE aegis_app")
        assert conn.execute("SELECT * FROM orders").fetchall() == []


def test_writing_a_row_for_another_tenant_fails(conn):
    with pytest.raises(psycopg.errors.InsufficientPrivilege), tenant_transaction(conn, "acme_logistics"):
        conn.execute("INSERT INTO sync_state VALUES ('globex_health', 'erp', 1)")


def test_the_tenant_does_not_stay_on_the_connection(conn):
    with tenant_transaction(conn, "acme_logistics"):
        pass
    row = conn.execute(
        "SELECT current_setting('app.tenant_id', true) AS tenant, current_user AS who"
    ).fetchone()
    assert not row["tenant"] and row["who"] != "aegis_app"


def test_restricted_document_is_found_only_by_its_group(conn, embedder):
    index_all(conn, embedder)
    question = "How large is the bonus pool this year?"

    def documents(principals):
        return {
            c["doc_id"]
            for c in hybrid_search(conn, embedder, "acme_logistics", principals, question, top_k=50)
        }

    assert "payroll-calendar" in documents(["group:all", "group:finance"])
    assert "payroll-calendar" not in documents(["group:all", "user:ana"])


def test_readable_chunks_are_found_behind_many_forbidden_ones(conn, embedder):
    """Fails when permissions are applied after LIMIT 20 instead of inside each search."""
    from services.rag_mcp.chunking import Chunk
    from services.rag_mcp.retrieval import index_document

    secret = [Chunk(f"s#{n}", "Bonus", "bonus bonus") for n in range(40)]
    index_document(conn, embedder, "acme_logistics", "s", secret, ["group:board"])
    index_document(
        conn,
        embedder,
        "acme_logistics",
        "p",
        [Chunk("p#1", "Notes", "The bonus is paid in March")],
        ["group:all"],
    )
    found = hybrid_search(conn, embedder, "acme_logistics", ["group:all"], "bonus")
    assert [c["chunk_id"] for c in found] == ["p#1"]
    assert found[0]["score"] == pytest.approx(2 / 61)
