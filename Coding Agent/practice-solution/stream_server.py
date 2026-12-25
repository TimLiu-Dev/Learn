"""Lesson 0005. Your own streaming server.

  uvicorn stream_server:app --app-dir practice --port 8100
  curl -N "http://127.0.0.1:8100/chat?q=Explain%20coroutines"
"""

import asyncio
import json
import time

import anthropic
from fastapi import FastAPI, Request
from fastapi.responses import StreamingResponse

from model import MODEL, client

app = FastAPI()
async_client = anthropic.AsyncAnthropic(base_url=client.base_url, api_key=client.api_key, timeout=300)
limit = asyncio.Semaphore(2)  # at most two questions at the same time


def event(name: str, data: dict) -> str:
    return f"event: {name}\ndata: {json.dumps(data)}\n\n"


async def answer(question: str, request: Request):
    start = time.monotonic()
    first = None
    async with limit:
        try:
            async with async_client.messages.stream(model=MODEL, max_tokens=4000, messages=[{"role": "user", "content": question}]) as stream:
                async for text in stream.text_stream:
                    if await request.is_disconnected():
                        print("The user left. The request to the model is closed.", flush=True)
                        return  # leaving the block closes the request, so the model does not work for nobody
                    first = first or time.monotonic() - start
                    yield event("text", {"text": text})
                final = await stream.get_final_message()
                yield event("done", {"stop_reason": final.stop_reason, "first_text_seconds": round(first or 0, 2), "seconds": round(time.monotonic() - start, 2)})
        except anthropic.APIError:
            # The status line was sent long ago, so an error must travel inside the stream.
            yield event("error", {"message": "The model did not answer. Please try again."})


@app.get("/chat")
async def chat(q: str, request: Request):
    return StreamingResponse(answer(q, request), media_type="text/event-stream")
