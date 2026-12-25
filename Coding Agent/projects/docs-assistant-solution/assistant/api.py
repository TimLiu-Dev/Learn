"""Milestone 6: the server.  uvicorn assistant.api:app --port 8200"""

import json
import os
from collections.abc import AsyncIterator
from contextlib import asynccontextmanager
from pathlib import Path

import anthropic
from fastapi import Depends, FastAPI, Header, HTTPException, Request
from fastapi.concurrency import run_in_threadpool
from fastapi.responses import FileResponse, StreamingResponse
from pydantic import BaseModel, Field

from .answer import UNKNOWN, check_answer, request_for
from .model import MODEL, client
from .search import search
from .limit import take
from .store import open_pool
from .trace import Trace

# A demo. A real company checks a signed token from its login system here.
USERS = {"demo-employee": ["all"], "demo-finance": ["all", "finance"]}
# For a public address. 0 means no limit, which is fine on your own computer.
QUESTIONS_PER_DAY = int(os.environ.get("QUESTIONS_PER_DAY") or 0)
model_client = anthropic.AsyncAnthropic(base_url=client.base_url, api_key=client.api_key, timeout=120)


@asynccontextmanager
async def lifespan(app: FastAPI):
    app.state.pool = open_pool()
    yield
    app.state.pool.close()


app = FastAPI(lifespan=lifespan)


class Question(BaseModel):
    text: str = Field(min_length=3, max_length=500)


def groups_of(authorization: str = Header("")) -> list[str]:
    """The groups come from the login, never from the request body. Otherwise everyone could write "finance" there."""
    groups = USERS.get(authorization.removeprefix("Bearer "))
    if groups is None:
        raise HTTPException(401, "Unknown user")
    return groups


def with_db(work, *arguments):
    """Run work(db, ...) with a connection from the pool. It blocks, so call it in a thread."""
    with app.state.pool.connection() as db:
        return work(db, *arguments)


def event(name: str, data) -> str:
    return f"event: {name}\ndata: {json.dumps(data)}\n\n"


async def answer_events(question: str, sources: list, trace: Trace, request: Request) -> AsyncIterator[str]:
    """The events of one answer:

    1. "sources": [{"number", "page", "heading"}, ...]
    2. "text": {"text": "..."} for each piece. Without sources: one piece with UNKNOWN, and no call to the model.
    3. "done": {"known", "cited", "problems"} from check_answer on the complete text.
    If the model stops with another reason than "end_turn", or the call fails (anthropic.APIError):
    "error" with {"message": "a sentence for the user"} instead of "done".
    Stop when the user has left (await request.is_disconnected()).
    Measure the call with trace.span("chat", ...) and add the token usage. Always save the trace (finally).

    event(name, data) above makes the text of one event. vars(checked) turns the result of check_answer into a dictionary.
    A name with dots needs two stars: trace.span("chat", **{"gen_ai.request.model": MODEL}).
    The stream works as in practice/stream_server.py, with **request_for(question, sources) and model_client.
    """
    # >>> your part: answer_events
    try:
        yield event("sources", [{"number": n, "page": s.page, "heading": s.heading} for n, s in enumerate(sources, 1)])
        if not sources:
            yield event("text", {"text": UNKNOWN})
            yield event("done", vars(check_answer(UNKNOWN, 0)))
            return
        text = ""
        with trace.span("chat", **{"gen_ai.operation.name": "chat", "gen_ai.request.model": MODEL}) as attributes:
            async with model_client.messages.stream(**request_for(question, sources)) as stream:
                async for piece in stream.text_stream:
                    if await request.is_disconnected():
                        return
                    text += piece
                    yield event("text", {"text": piece})
                final = await stream.get_final_message()
            attributes["gen_ai.usage.input_tokens"] = final.usage.input_tokens
            attributes["gen_ai.usage.output_tokens"] = final.usage.output_tokens
        if final.stop_reason == "end_turn":
            yield event("done", vars(check_answer(text, len(sources))))
        else:
            yield event("error", {"message": "The answer is incomplete. Please ask a shorter question."})
    except anthropic.APIError:
        yield event("error", {"message": "The model did not answer. Please try again."})
    finally:
        trace.save()
    # <<< end


@app.post("/ask")
async def ask(question: Question, request: Request, groups: list[str] = Depends(groups_of)):
    if QUESTIONS_PER_DAY and not await run_in_threadpool(with_db, take, QUESTIONS_PER_DAY):
        raise HTTPException(429, "The limit for today is reached. Please come back tomorrow.")
    trace = Trace()
    with trace.span("search", groups=groups):
        sources = await run_in_threadpool(with_db, search, question.text, groups)
    return StreamingResponse(answer_events(question.text, sources, trace, request), media_type="text/event-stream")


@app.get("/health")
def health():
    chunks = with_db(lambda db: db.execute("SELECT count(*) FROM chunks").fetchone()[0])
    if not chunks:
        raise HTTPException(503, "The handbook is not loaded")
    return {"chunks": chunks}


@app.get("/")
def page():
    return FileResponse(Path(__file__).resolve().parents[1] / "static" / "index.html")
