"""A server that behaves like a GPU under load, without a GPU and without a model.

    python practice/47-vllm/fake_gpu.py --port 8000

Use it to practise a load test before you pay for a machine. The numbers are invented, but the shape is real:
all running requests share the machine, more requests than --max-num-seqs wait in a queue, and long prompts slow
everybody down. It writes the word "sea" again and again, and offers a few of vLLM's metrics at /metrics.
"""
import argparse
import asyncio
import contextlib
import json
import time

import uvicorn
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse, PlainTextResponse, StreamingResponse

parser = argparse.ArgumentParser()
parser.add_argument("--host", default="127.0.0.1")
parser.add_argument("--port", type=int, default=8000)
parser.add_argument("--model", default="fake-model")
parser.add_argument("--max-num-seqs", type=int, default=32, help="requests that run at the same time")
parser.add_argument("--max-num-queued-reqs", type=int, default=10_000, help="more requests than this in total get HTTP 503")
parser.add_argument("--step-ms", type=float, default=12, help="time of one step with one request: one token for each running request")
parser.add_argument("--per-request-ms", type=float, default=0.5, help="extra time of a step for every further request")
parser.add_argument("--read-speed", type=float, default=8000, help="prompt tokens per second")
parser.add_argument("--load-seconds", type=float, default=0, help="time until the model is loaded: /health answers 503")
args = parser.parse_args()

waiting, running = [], []
totals = {"prompt": 0, "generation": 0, "rejected": 0}
started = time.monotonic()


class Job:
    def __init__(self, prompt, tokens):
        self.prompt, self.tokens, self.out = prompt, tokens, asyncio.Queue()


async def engine():
    """Continuous batching: after each step, finished requests leave and waiting requests come in."""
    while True:
        read = 0
        while waiting and len(running) < args.max_num_seqs and read < 8192:
            job = waiting.pop(0)
            read += job.prompt
            running.append(job)
        if not running:
            await asyncio.sleep(0.001)
            continue
        await asyncio.sleep((args.step_ms + args.per_request_ms * (len(running) - 1)) / 1000 + read / args.read_speed)
        totals["prompt"] += read
        for job in list(running):
            job.tokens -= 1
            totals["generation"] += 1
            job.out.put_nowait(job.tokens)
            if job.tokens <= 0:
                running.remove(job)


@contextlib.asynccontextmanager
async def lifespan(app):
    task = asyncio.create_task(engine())
    yield
    task.cancel()


app = FastAPI(lifespan=lifespan)


@app.get("/health")
async def health():
    return PlainTextResponse("", 200 if time.monotonic() - started >= args.load_seconds else 503)


@app.get("/v1/models")
async def models():
    return {"object": "list", "data": [{"id": args.model, "object": "model", "root": args.model}]}


@app.get("/metrics")
async def metrics():
    return PlainTextResponse(
        f"vllm:num_requests_running {len(running)}\nvllm:num_requests_waiting {len(waiting)}\n"
        f"vllm:prompt_tokens_total {totals['prompt']}\nvllm:generation_tokens_total {totals['generation']}\n"
        f"vllm:admission_rejections_total {totals['rejected']}\n")


@app.post("/v1/chat/completions")
@app.post("/v1/completions")
async def complete(request: Request):
    body = await request.json()
    chat = "messages" in body
    if len(waiting) + len(running) >= args.max_num_queued_reqs:
        totals["rejected"] += 1
        return JSONResponse({"error": {"message": "The queue is full.", "code": 503}}, 503)
    text = json.dumps(body["messages"]) if chat else str(body["prompt"])
    count = body.get("max_tokens") or body.get("max_completion_tokens") or 128
    job = Job(max(1, len(text) // 4), count)
    usage = {"prompt_tokens": job.prompt, "completion_tokens": count, "total_tokens": job.prompt + count}
    waiting.append(job)

    async def tokens():
        try:
            while True:
                left = await job.out.get()
                yield left
                if left <= 0:
                    return
        finally:  # the client went away, or the answer is complete
            for group in (waiting, running):
                if job in group:
                    group.remove(job)

    def choice(piece, finish=None):
        return {"index": 0, "finish_reason": finish, **({"delta": {"content": piece}} if chat else {"text": piece})}

    kind = "chat.completion.chunk" if chat else "text_completion"
    if not body.get("stream"):
        async for _ in tokens():
            pass
        words = " sea" * count
        message = {"index": 0, "finish_reason": "length", **({"message": {"role": "assistant", "content": words}} if chat else {"text": words})}
        return {"object": kind.replace(".chunk", ""), "model": args.model, "choices": [message], "usage": usage}

    async def events():
        async for left in tokens():
            yield f"data: {json.dumps({'object': kind, 'model': args.model, 'choices': [choice(' sea', None if left > 0 else 'length')]})}\n\n"
        yield f"data: {json.dumps({'object': kind, 'model': args.model, 'choices': [], 'usage': usage})}\n\ndata: [DONE]\n\n"

    return StreamingResponse(events(), media_type="text/event-stream")


if __name__ == "__main__":
    uvicorn.run(app, host=args.host, port=args.port, log_level="warning")
