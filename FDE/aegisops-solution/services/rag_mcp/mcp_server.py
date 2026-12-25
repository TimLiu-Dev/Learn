"""E3: offer the same abilities to any MCP client, with the same rules.

Run it with:  uv run --env-file .env python -m services.rag_mcp.mcp_server
The README shows how to connect an AI client.
"""

from __future__ import annotations

import os
from collections.abc import Callable, Iterator
from contextlib import contextmanager
from typing import Any

import psycopg
from mcp.server.auth.middleware.auth_context import get_access_token
from mcp.server.auth.provider import AccessToken
from mcp.server.auth.settings import AuthSettings
from mcp.server.mcpserver import MCPServer
from mcp.server.mcpserver.exceptions import ToolError

from services.auth import Caller, NotAuthenticated, key_finder_from_env, load_principals, verify_token
from services.db import connect
from services.rag_mcp.approvals import ApprovalError, request_refund
from services.rag_mcp.embeddings import Embedder, embedder_from_env
from services.rag_mcp.retrieval import hybrid_search
from services.rag_mcp.text2sql_guard import UnsafeSql, run_report


def add_tools(
    server: MCPServer,
    open_conn: Callable[[], psycopg.Connection],
    embedder: Embedder,
    current_caller: Callable[[], Caller],
) -> None:
    """Register three tools. The model never supplies the tenant or the user: call current_caller().

    - search_documents(question: str) -> list of {"chunk_id", "section", "body"}
    - run_order_report(sql: str) -> list of rows, each value as str(value)
    - ask_for_refund(order_id: str, amount_usd: str) -> {"approval_id", "status": "pending"}

    Every call opens its own connection (with open_conn() as conn). Tools run in parallel threads, and on a shared
    connection one customer's query could run inside another customer's transaction.
    Every tool calls load_principals first, so a person who was switched off is refused at once.
    Raise ToolError with a short text for UnsafeSql, ApprovalError and NotAuthenticated: the model reads it.
    The docstring of a tool is what the model sees. Say what the tool does and when to use it.
    """

    # >>> your part: E3
    @contextmanager
    def session() -> Iterator[tuple[psycopg.Connection, Caller, list[str]]]:
        caller = current_caller()
        with open_conn() as conn:
            try:
                yield conn, caller, load_principals(conn, caller)
            except NotAuthenticated as error:
                raise ToolError("You no longer have access.") from error
            except UnsafeSql as error:
                raise ToolError(str(error)) from error
            except ApprovalError as error:
                raise ToolError(error.code) from error

    @server.tool()
    def search_documents(question: str) -> list[dict[str, Any]]:
        """Search the company's policies and runbooks. Use it before answering any policy question."""
        with session() as (conn, caller, principals):
            found = hybrid_search(conn, embedder, caller.tenant_id, principals, question)
        return [{key: chunk[key] for key in ("chunk_id", "section", "body")} for chunk in found]

    @server.tool()
    def run_order_report(sql: str) -> list[dict[str, str]]:
        """Run one read-only PostgreSQL SELECT on orders(order_id, account_ref, amount_usd, status, updated_at_ms)."""
        with session() as (conn, caller, _):
            rows = run_report(conn, caller.tenant_id, sql)
        return [{key: str(value) for key, value in row.items()} for row in rows]

    @server.tool()
    def ask_for_refund(order_id: str, amount_usd: str) -> dict[str, str]:
        """Ask a person to approve a refund. This does not pay anything. Tell the user it is waiting."""
        with session() as (conn, caller, _):
            return {"approval_id": request_refund(conn, caller, order_id, amount_usd), "status": "pending"}

    # <<< end


class LoginTokenVerifier:
    """Checks the caller's token on every MCP request. Given to you."""

    def __init__(self) -> None:
        self._find_key = key_finder_from_env()

    async def verify_token(self, token: str) -> AccessToken | None:
        try:
            caller = verify_token(
                token, self._find_key, os.environ["AEGIS_ISSUER"], os.environ["AEGIS_AUDIENCE"]
            )
        except NotAuthenticated:
            return None
        return AccessToken(token=token, client_id=caller.tenant_id, subject=caller.user_id, scopes=[])


def caller_from_request() -> Caller:
    """Given to you."""
    token = get_access_token()
    if token is None or token.subject is None:
        raise ToolError("Not signed in.")
    return Caller(tenant_id=token.client_id, user_id=token.subject)


def main() -> None:
    url = os.environ.get("AEGIS_MCP_URL", "http://localhost:8100")
    server = MCPServer(
        "aegisops",
        instructions="Orders and policies of the signed-in user's company.",
        token_verifier=LoginTokenVerifier(),
        auth=AuthSettings(
            issuer_url=os.environ["AEGIS_ISSUER"],
            resource_server_url=url,
            validate_token_resource=False,  # verify_token already checks the audience
        ),
    )
    add_tools(server, lambda: connect(os.environ["DATABASE_URL"]), embedder_from_env(), caller_from_request)
    server.run(transport="streamable-http", port=8100)


if __name__ == "__main__":
    main()
