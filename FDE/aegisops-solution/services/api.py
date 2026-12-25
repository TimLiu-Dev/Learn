"""The HTTP API. Given to you: it only connects the parts you write.

Run it with:  uv run --env-file .env uvicorn services.api:app --reload
"""

from __future__ import annotations

import json
import logging
import os
import time
from collections.abc import Iterator
from contextlib import asynccontextmanager
from pathlib import Path
from typing import Annotated, Any

from fastapi import Depends, FastAPI, Header, HTTPException, Request
from fastapi.responses import StreamingResponse
from fastapi.staticfiles import StaticFiles
from psycopg import Connection
from pydantic import BaseModel, Field

from services.auth import Caller, NotAuthenticated, key_finder_from_env, load_principals, verify_token
from services.db import connect, migrate
from services.ingest.hmac_guard import verify_signature
from services.ingest.store import ingest_event
from services.orders import BadCursor, list_orders
from services.rag_mcp.answer import AnthropicLlm, answer_question
from services.rag_mcp.approvals import ApprovalError, decide, list_pending
from services.rag_mcp.embeddings import embedder_from_env
from services.telemetry import configure_tracing
from services.tenants import load_tenant

log = logging.getLogger("aegisops")
WORKBENCH = Path(__file__).resolve().parents[1] / "apps" / "workbench" / "dist"


@asynccontextmanager
async def lifespan(app: FastAPI):
    with connect(os.environ["DATABASE_URL"]) as conn:
        migrate(conn)
    app.state.embedder = embedder_from_env()
    app.state.find_key = key_finder_from_env()
    app.state.make_llm = AnthropicLlm  # called per question, so the API starts without a credential
    configure_tracing()
    yield


app = FastAPI(title="AegisOps", lifespan=lifespan)


def get_conn() -> Iterator[Connection]:
    """One connection per request. Simple, and enough here. A busy service uses psycopg_pool."""
    with connect(os.environ["DATABASE_URL"]) as conn:
        yield conn


Conn = Annotated[Connection, Depends(get_conn)]


class SignedIn(BaseModel):
    tenant_id: str
    user_id: str
    principals: list[str]

    @property
    def caller(self) -> Caller:
        return Caller(self.tenant_id, self.user_id)


def signed_in(request: Request, conn: Conn, authorization: Annotated[str, Header()] = "") -> SignedIn:
    scheme, _, token = authorization.partition(" ")
    if scheme.lower() != "bearer" or not token:
        raise HTTPException(401, "Sign in first")
    try:
        caller = verify_token(
            token, request.app.state.find_key, os.environ["AEGIS_ISSUER"], os.environ["AEGIS_AUDIENCE"]
        )
        principals = load_principals(conn, caller)
    except NotAuthenticated:
        raise HTTPException(401, "Sign in first") from None
    return SignedIn(tenant_id=caller.tenant_id, user_id=caller.user_id, principals=principals)


User = Annotated[SignedIn, Depends(signed_in)]


@app.get("/healthz")
def healthz() -> dict[str, str]:
    """The process is alive. It must not touch the database, or a database outage restarts every pod."""
    return {"status": "ok"}


@app.get("/readyz")
def readyz(conn: Conn) -> dict[str, str]:
    """Ready for traffic: the database answers."""
    conn.execute("SELECT 1")
    return {"status": "ready"}


@app.post("/v1/webhooks/{tenant_id}")
async def webhook(
    tenant_id: str,
    request: Request,
    conn: Conn,
    x_webhook_timestamp: Annotated[str, Header()] = "",
    x_webhook_signature: Annotated[str, Header()] = "",
) -> dict[str, Any]:
    raw_body = await request.body()
    tenant = load_tenant(tenant_id)
    secret = os.environ.get(tenant["webhook_secret_env"], "") if tenant else ""
    # An unknown tenant, a missing secret and a bad signature look the same from outside.
    if (
        not tenant
        or not secret
        or verify_signature(secret, raw_body, x_webhook_timestamp, x_webhook_signature, int(time.time()))
    ):
        raise HTTPException(401, "Webhook rejected")
    # A quarantined event still gets 200: it is stored, and sending it again would not improve it.
    return ingest_event(conn, tenant, raw_body)


@app.get("/v1/orders")
def orders(user: User, conn: Conn, cursor: str | None = None, limit: int = 25) -> dict[str, Any]:
    try:
        return list_orders(conn, user.tenant_id, cursor, limit)
    except BadCursor:
        raise HTTPException(400, "Bad cursor") from None


class Question(BaseModel):
    question: str = Field(min_length=1, max_length=2000)


@app.post("/v1/copilot/query")
def query(body: Question, user: User, request: Request, conn: Conn) -> StreamingResponse:
    embedder = request.app.state.embedder
    llm = request.app.state.make_llm(user.tenant_id)

    def stream() -> Iterator[str]:
        try:
            for event in answer_question(conn, embedder, llm, user.tenant_id, user.principals, body.question):
                yield f"data: {json.dumps(event)}\n\n"
        except Exception:
            # The status 200 is already sent, so the browser can only learn about a crash through an event.
            log.exception("copilot stream failed")
            yield f"data: {json.dumps({'type': 'error', 'message': 'Something went wrong. Try again.'})}\n\n"

    return StreamingResponse(stream(), media_type="text/event-stream", headers={"Cache-Control": "no-store"})


@app.get("/v1/approvals")
def approvals(user: User, conn: Conn) -> list[dict[str, Any]]:
    return list_pending(conn, user.caller)


class Decision(BaseModel):
    approve: bool


@app.post("/v1/approvals/{approval_id}/decision")
def decision(approval_id: str, body: Decision, user: User, conn: Conn) -> dict[str, str]:
    try:
        return {"status": decide(conn, user.caller, user.principals, approval_id, body.approve)}
    except ApprovalError as error:
        raise HTTPException(403 if error.code == "NOT_ALLOWED" else 409, error.code) from None


# In the container the built workbench is served from the same address. This must stay the last route.
if WORKBENCH.is_dir():
    app.mount("/", StaticFiles(directory=WORKBENCH, html=True))
