"""A model server without a model. It speaks the OpenAI chat API and fails on command.

    python practice/45-gateway/fake_upstream.py --port 8101 --name mac

Change its behaviour while it runs:
    curl -X POST localhost:8101/fake -d '{"mode": "die_early"}'

Modes:
    ok          answers normally
    error       HTTP 500
    busy        HTTP 429
    refuse      HTTP 400, as for a prompt that is too long
    die_early   HTTP 200, then the connection breaks before the first token
    die_late    the connection breaks after three tokens
    hang        accepts the request and never answers
    stall       sends three tokens, then nothing more
Other settings: first (seconds to the first token), gap (seconds between tokens), tokens.
"""
import argparse
import asyncio
import json

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse, StreamingResponse


def create_fake(name="fake", **settings):
    app = FastAPI()
    state = {"mode": "ok", "first": 0.0, "gap": 0.0, "tokens": 5, **settings}
    seen = {"requests": 0, "active": 0, "finished": 0, "cancelled": 0, "last_body": None, "last_auth": None}
    app.state.fake, app.state.seen = state, seen

    @app.post("/fake")
    async def change(request: Request):
        state.update(json.loads(await request.body()))
        return state

    @app.get("/fake")
    async def show():
        return {**state, **seen}

    @app.get("/v1/models")
    async def models():
        if state["mode"] == "error":
            return JSONResponse({"error": {"message": "broken"}}, 500)
        return {"object": "list", "data": [{"id": name, "object": "model"}]}

    @app.post("/v1/chat/completions")
    async def chat(request: Request):
        body = await request.json()
        seen["requests"] += 1
        seen["last_body"], seen["last_auth"] = body, request.headers.get("authorization")
        for mode, status in (("error", 500), ("busy", 429), ("refuse", 400)):
            if state["mode"] == mode:
                return JSONResponse({"error": {"message": f"{name} says {mode}"}}, status)
        count = min(state["tokens"], body.get("max_tokens") or state["tokens"])
        usage = {"prompt_tokens": 10, "completion_tokens": count, "total_tokens": 10 + count}

        def piece(delta, finish=None, **more):
            choices = [{"index": 0, "delta": delta, "finish_reason": finish}]
            return f"data: {json.dumps({'object': 'chat.completion.chunk', 'model': body['model'], 'choices': choices, **more})}\n\n"

        async def write():
            seen["active"] += 1
            done = False
            try:
                yield piece({"role": "assistant", "content": ""})
                if state["mode"] == "die_early":
                    raise ConnectionResetError("the fake server died before the first token")
                await asyncio.sleep(3600 if state["mode"] == "hang" else state["first"])
                for i in range(count):
                    if i == 3 and state["mode"] == "die_late":
                        raise ConnectionResetError("the fake server died after three tokens")
                    if i == 3 and state["mode"] == "stall":
                        await asyncio.sleep(3600)
                    yield piece({"content": f"{name}{i} "})
                    await asyncio.sleep(state["gap"])
                yield piece({}, "stop")
                if (body.get("stream_options") or {}).get("include_usage"):
                    yield f"data: {json.dumps({'object': 'chat.completion.chunk', 'choices': [], 'usage': usage})}\n\n"
                yield "data: [DONE]\n\n"
                done = True
            finally:
                seen["active"] -= 1
                seen["finished" if done else "cancelled"] += 1

        if body.get("stream"):
            return StreamingResponse(write(), media_type="text/event-stream")
        await asyncio.sleep(3600 if state["mode"] in ("hang", "stall") else state["first"] + count * state["gap"])
        if state["mode"].startswith("die"):
            return JSONResponse({"error": {"message": "died"}}, 500)
        text = "".join(f"{name}{i} " for i in range(count))
        return {"object": "chat.completion", "model": body["model"], "usage": usage,
                "choices": [{"index": 0, "message": {"role": "assistant", "content": text}, "finish_reason": "stop"}]}

    return app


if __name__ == "__main__":
    import uvicorn

    parser = argparse.ArgumentParser()
    parser.add_argument("--port", type=int, default=8101)
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--name", default="fake")
    parser.add_argument("--first", type=float, default=0.2)
    parser.add_argument("--gap", type=float, default=0.02)
    parser.add_argument("--tokens", type=int, default=50)
    a = parser.parse_args()
    uvicorn.run(create_fake(a.name, first=a.first, gap=a.gap, tokens=a.tokens), host=a.host, port=a.port, log_level="warning")
