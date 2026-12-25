import asyncio
import json
from concurrent.futures import ThreadPoolExecutor

import psycopg
import pytest
from mcp import Client
from mcp.server.mcpserver import MCPServer

from services.auth import Caller
from services.db import connect
from services.rag_mcp.approvals import APPROVER_GROUP, ApprovalError, decide, list_pending, request_refund
from services.rag_mcp.index_docs import index_all
from services.rag_mcp.mcp_server import add_tools

ANA, BO = Caller("acme_logistics", "ana"), Caller("acme_logistics", "bo")
APPROVER = ["group:all", APPROVER_GROUP]


def refunds(conn):
    return [(r["order_id"], str(r["amount_usd"])) for r in conn.execute("SELECT * FROM refunds").fetchall()]


def refused(code, action):
    with pytest.raises(ApprovalError) as error:
        action()
    assert error.value.code == code


def test_asking_pays_nothing_and_approving_pays_the_exact_request(conn, add_order):
    add_order("O-1", "100.00")
    approval_id = request_refund(conn, ANA, "O-1", "10.50")
    assert refunds(conn) == []
    assert list_pending(conn, BO)[0]["arguments"] == {"order_id": "O-1", "amount_usd": "10.50"}
    assert decide(conn, BO, APPROVER, approval_id, True) == "executed"
    assert refunds(conn) == [("O-1", "10.50")]


def test_each_request_needs_its_own_approval(conn, add_order):
    """The old version reused one approval for every amount."""
    add_order("O-1", "100.00")
    small, large = (request_refund(conn, ANA, "O-1", amount) for amount in ("10", "99"))
    assert small != large
    decide(conn, BO, APPROVER, small, True)
    assert refunds(conn) == [("O-1", "10.00")]


def test_rejected_request_pays_nothing_and_can_be_asked_again(conn, add_order):
    add_order("O-1")
    approval_id = request_refund(conn, ANA, "O-1", "10")
    assert decide(conn, BO, APPROVER, approval_id, False) == "rejected"
    refused("NOT_PENDING", lambda: decide(conn, BO, APPROVER, approval_id, True))
    assert refunds(conn) == []
    assert request_refund(conn, ANA, "O-1", "10") != approval_id


@pytest.mark.parametrize("amount", ["0", "-5", "100.01", "1.005", "NaN", "Infinity", "ten", ""])
def test_impossible_amounts(conn, add_order, amount):
    add_order("O-1", "100.00")
    refused("INVALID_REFUND", lambda: request_refund(conn, ANA, "O-1", amount))


def test_unknown_order_and_other_tenants_order(conn, add_order):
    add_order("THEIRS", tenant="globex_health")
    for order_id in ("MISSING", "THEIRS"):
        refused("INVALID_REFUND", lambda order_id=order_id: request_refund(conn, ANA, order_id, "1"))


def test_who_may_decide(conn, add_order):
    add_order("O-1")
    approval_id = request_refund(conn, ANA, "O-1", "10")
    refused("NOT_ALLOWED", lambda: decide(conn, BO, ["group:all"], approval_id, True))
    refused("NOT_ALLOWED", lambda: decide(conn, ANA, APPROVER, approval_id, True))
    refused("NOT_ALLOWED", lambda: decide(conn, ANA, APPROVER, approval_id, False))
    refused("NOT_PENDING", lambda: decide(conn, Caller("globex_health", "bo"), APPROVER, approval_id, True))
    refused("NOT_PENDING", lambda: decide(conn, BO, APPROVER, "not-an-id", True))
    assert len(list_pending(conn, BO)) == 1


def test_ten_clicks_at_once_pay_once(database_url, conn, add_order):
    add_order("O-1")
    approval_id = request_refund(conn, ANA, "O-1", "10")

    def click(_):
        with connect(database_url) as own:
            try:
                return decide(own, BO, APPROVER, approval_id, True)
            except ApprovalError as error:
                return error.code

    with ThreadPoolExecutor(10) as pool:
        results = list(pool.map(click, range(10)))
    assert sorted(results) == ["NOT_PENDING"] * 9 + ["executed"]
    assert len(refunds(conn)) == 1


def call(database_url, embedder, tool, arguments, caller=ANA):
    """Talk to the server through a real MCP client, in memory."""
    server = MCPServer("test")
    add_tools(server, lambda: connect(database_url), embedder, lambda: caller)

    async def run():
        async with Client(server) as client:
            return await client.call_tool(tool, arguments)

    return asyncio.run(run())


def test_mcp_tools_do_not_ask_the_model_who_is_calling(database_url, embedder):
    server = MCPServer("test")
    add_tools(server, lambda: connect(database_url), embedder, lambda: ANA)

    async def run():
        async with Client(server) as client:
            return (await client.list_tools()).tools

    tools = {tool.name: tool for tool in asyncio.run(run())}
    assert set(tools) == {"search_documents", "run_order_report", "ask_for_refund"}
    assert all(tool.description for tool in tools.values())
    assert "tenant" not in json.dumps([tool.input_schema for tool in tools.values()])


def test_mcp_tools_work_and_respect_permissions(database_url, conn, embedder, add_order, add_user):
    index_all(conn, embedder)
    add_order("O-1")
    add_user("ana", [])
    text = str(call(database_url, embedder, "search_documents", {"question": "bonus pool this year"}).content)
    assert "refund-policy" in text or "incident-runbook" in text
    assert "1.2 million" not in text
    assert "O-1" in str(
        call(database_url, embedder, "run_order_report", {"sql": "SELECT order_id FROM orders"}).content
    )
    assert "pending" in str(
        call(database_url, embedder, "ask_for_refund", {"order_id": "O-1", "amount_usd": "5"}).content
    )
    assert refunds(conn) == []


@pytest.mark.parametrize(
    ("tool", "arguments", "message"),
    [
        ("run_order_report", {"sql": "DELETE FROM orders"}, "SELECT"),
        ("ask_for_refund", {"order_id": "NOPE", "amount_usd": "5"}, "INVALID_REFUND"),
    ],
)
def test_mcp_errors_tell_the_model_what_to_change(
    database_url, conn, embedder, add_user, tool, arguments, message
):
    add_user("ana", [])
    result = call(database_url, embedder, tool, arguments)
    assert result.is_error and message in str(result.content)


@pytest.mark.parametrize(
    ("tool", "arguments"),
    [
        ("search_documents", {"question": "refund"}),
        ("run_order_report", {"sql": "SELECT order_id FROM orders"}),
        ("ask_for_refund", {"order_id": "O-1", "amount_usd": "5"}),
    ],
)
def test_mcp_refuses_a_person_who_was_switched_off(
    database_url, conn, embedder, add_order, add_user, tool, arguments
):
    add_order("O-1")
    add_user("ana", [], active=False)
    assert call(database_url, embedder, tool, arguments).is_error
    assert list_pending(conn, BO) == []


def test_parallel_calls_stay_in_their_own_tenant(database_url, conn, embedder, add_order, add_user):
    tenants = ("acme_logistics", "globex_health")
    for tenant in tenants:
        add_order(f"ONLY-{tenant}", tenant=tenant)
        add_user("ana", [], tenant=tenant)

    def report(n):
        tenant = tenants[n % 2]
        rows = call(
            database_url,
            embedder,
            "run_order_report",
            {"sql": "SELECT order_id FROM orders"},
            Caller(tenant, "ana"),
        )
        return [item.text for item in rows.content] == [f'{{"order_id":"ONLY-{tenant}"}}']

    with ThreadPoolExecutor(8) as pool:
        assert all(pool.map(report, range(24)))


def test_the_decision_records_who_and_when(conn, add_order):
    add_order("O-1")
    decide(conn, BO, APPROVER, request_refund(conn, ANA, "O-1", "10"), True)
    row = conn.execute("SELECT decided_by, decided_at FROM approvals").fetchone()
    assert row["decided_by"] == "bo" and row["decided_at"] is not None


def test_a_failed_payment_leaves_the_approval_pending(conn, add_order):
    add_order("O-1")
    approval_id = request_refund(conn, ANA, "O-1", "10")
    conn.execute("ALTER TABLE refunds ADD CONSTRAINT payment_is_down CHECK (amount_usd < 0)")
    with pytest.raises(psycopg.errors.CheckViolation):
        decide(conn, BO, APPROVER, approval_id, True)
    assert len(list_pending(conn, BO)) == 1


def test_refunds_of_one_order_never_exceed_its_amount(database_url, conn, add_order):
    add_order("O-1", "100.00")
    approvals = [request_refund(conn, ANA, "O-1", "40") for _ in range(8)]

    def approve(approval_id):
        with connect(database_url) as own:
            try:
                return decide(own, BO, APPROVER, approval_id, True)
            except ApprovalError as error:
                return error.code

    with ThreadPoolExecutor(8) as pool:
        results = list(pool.map(approve, approvals))
    assert sorted(results) == ["INVALID_REFUND"] * 6 + ["executed"] * 2
    assert refunds(conn) == [("O-1", "40.00")] * 2
    assert len(list_pending(conn, BO)) == 6
