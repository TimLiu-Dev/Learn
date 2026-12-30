"""A gateway in front of several OpenAI-compatible model servers.

    python practice/45-gateway/solution/gateway.py practice/45-gateway/config.toml --port 9000

What it does: keys (stored as hashes), limits per key, model aliases, health checks,
fallback to another server before the first token, streaming, timeouts, cancellation.
What it does not do: limits across several gateway processes. All counters live in memory, so run one process.
"""
import argparse
import asyncio
import contextlib
import hashlib
import json
import logging
import math
import os
import time
import tomllib
import uuid
from dataclasses import dataclass, field

import httpx
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse, Response, StreamingResponse

log = logging.getLogger("gateway")
MAX_BODY = 5_000_000  # bytes
# Only these fields go to the model server. A field that the gateway does not know is an error, not a surprise.
ALLOWED = {
    "model", "messages", "stream", "stream_options", "max_tokens", "max_completion_tokens", "temperature", "top_p", "top_k",
    "min_p", "stop", "seed", "n", "presence_penalty", "frequency_penalty", "repetition_penalty", "response_format", "tools",
    "tool_choice", "parallel_tool_calls", "reasoning_effort", "chat_template_kwargs", "user",
}


class GatewayError(Exception):
    """An error that the client sees, in the format of the OpenAI API."""

    def __init__(self, status, code, message, retry_after=None):
        super().__init__(message)
        self.status, self.code, self.message, self.retry_after = status, code, message, retry_after

    def response(self):
        headers = {"Retry-After": str(math.ceil(self.retry_after))} if self.retry_after else {}
        return JSONResponse({"error": {"message": self.message, "type": "gateway_error", "code": self.code}}, self.status, headers)


class UpstreamFailed(Exception):
    """This server did not produce a first token. Another server may try."""


class Refused(Exception):
    """The server says that the request itself is wrong. Another server would say the same."""

    def __init__(self, status, content):
        super().__init__(f"HTTP {status}")
        self.status, self.content = status, content


# ---------- Keys and limits ----------

def hash_key(key):
    return hashlib.sha256(key.encode()).hexdigest()


class Bucket:
    """Holds up to `per_minute` units and fills up again evenly. Every request takes units out."""

    def __init__(self, per_minute, clock=time.monotonic):
        self.size = self.level = per_minute
        self.clock, self.at = clock, clock()

    def take(self, amount):
        """Take the units and return 0, or take nothing and return the seconds to wait."""
        now = self.clock()
        self.level = min(self.size, self.level + (now - self.at) * self.size / 60)
        self.at = now
        if amount <= self.level:
            self.level -= amount
            return 0
        return (amount - self.level) / (self.size / 60)

    def give_back(self, amount):
        """Return units that were reserved and not used. A negative amount takes more."""
        self.level = min(self.size, self.level + amount)


@dataclass
class Key:
    name: str
    models: list
    requests: Bucket
    tokens: Bucket


def find_key(keys, header):
    """The Key for an Authorization header. `keys` is a dict from hash to Key."""
    scheme, _, secret = (header or "").partition(" ")
    key = keys.get(hash_key(secret.strip())) if scheme.lower() == "bearer" else None
    if key is None:
        raise GatewayError(401, "invalid_api_key", "Missing or unknown API key.")
    return key


def estimate_prompt_tokens(body):
    """A rough number, before the model server has counted: 4 characters for a token, 1,000 tokens for an image."""
    tokens = len(json.dumps(body.get("tools") or "")) / 4
    for message in body["messages"]:
        content = message.get("content") or ""
        for part in content if isinstance(content, list) else [{"text": content}]:
            text = part.get("text") if isinstance(part, dict) else None
            tokens += len(text) / 4 if isinstance(text, str) else 1000
        tokens += len(json.dumps(message.get("tool_calls") or "")) / 4
    return round(tokens) + 1


# ---------- Model servers ----------

@dataclass
class Upstream:
    name: str
    url: str
    key: str = ""
    max_active: int = 4
    active: int = 0
    fails: int = 0  # health checks or requests that failed in a row

    @property
    def healthy(self):
        return self.fails < 2

    def headers(self, traceparent=None):
        headers = {"Authorization": f"Bearer {self.key}"} if self.key else {}
        return {**headers, "traceparent": traceparent} if traceparent else headers


@dataclass
class Record:
    """Everything about one request except its text. Logs, metrics and traces are made from this."""
    id: str
    key: str = ""
    model: str = ""
    stream: bool = False
    status: int = 0
    error: str = ""
    upstream: str = ""
    traceparent: str = ""
    steps: list = field(default_factory=list)  # one dict for every server that was asked
    prompt_tokens: int = 0
    completion_tokens: int = 0
    counted: bool = False           # True if the server reported the token numbers, False if they are an estimate
    started: float = field(default_factory=time.monotonic)
    started_at: float = field(default_factory=time.time)
    first_token: float | None = None  # seconds after the start
    seconds: float | None = None


@dataclass
class Opened:
    """An answer that has begun."""
    upstream: Upstream
    response: httpx.Response
    held: list = field(default_factory=list)  # events that arrived up to and including the first token
    events: object = None                     # the rest
    usage: dict | None = None                 # only without streaming


async def sse_events(response):
    """Complete events. One network packet can hold half an event, or many events."""
    lines = []
    async for line in response.aiter_lines():
        if line:
            lines.append(line)
        elif lines:
            yield "\n".join(lines)
            lines = []


def data_of(event):
    """The JSON of an event, or {} for comments and for [DONE]."""
    text = "\n".join(line[5:].strip() for line in event.split("\n") if line.startswith("data:"))
    return json.loads(text) if text.startswith("{") else {}


def has_token(data):
    for choice in data.get("choices") or []:
        delta = choice.get("delta") or {}
        if choice.get("finish_reason") or any(delta.get(k) for k in ("content", "reasoning_content", "reasoning", "tool_calls")):
            return True
    return False


class Gateway:
    def __init__(self, config, client, observers=()):
        settings = config.get("gateway", {})
        self.first_token_timeout = settings.get("first_token_timeout", 90)
        self.gap_timeout = settings.get("gap_timeout", 30)
        self.answer_timeout = settings.get("answer_timeout", 300)
        self.health_every = settings.get("health_every", 10)
        self.default_max_tokens = settings.get("default_max_tokens", 1024)
        self.highest_max_tokens = settings.get("highest_max_tokens", 8192)
        self.client, self.observers = client, observers
        self.upstreams = {
            name: Upstream(name, u["url"].rstrip("/"), os.environ.get(u.get("key_env", ""), ""), u.get("max_active", 4))
            for name, u in config["upstreams"].items()
        }
        self.models = {alias: m["targets"] for alias, m in config["models"].items()}
        self.keys = {
            k["sha256"].lower(): Key(name, k["models"], Bucket(k["requests_per_minute"]), Bucket(k["tokens_per_minute"]))
            for name, k in config["keys"].items()
        }

    # ----- Before the model server -----

    def prepare(self, key, body):
        """Check the request and make the body for the model server."""
        if not isinstance(body, dict) or not isinstance(body.get("messages"), list) or not all(isinstance(m, dict) for m in body["messages"]):
            raise GatewayError(400, "bad_request", "The body must be a JSON object with a list of messages.")
        if not isinstance(body.get("stream_options") or {}, dict):
            raise GatewayError(400, "bad_request", "stream_options must be an object.")
        unknown = sorted(set(body) - ALLOWED)
        if unknown:
            raise GatewayError(400, "unknown_field", f"The gateway does not accept these fields: {', '.join(unknown)}.")
        if body.get("model") not in key.models or body["model"] not in self.models:
            raise GatewayError(404, "model_not_found", f"Your key has no model {body.get('model')!r}. Available: {', '.join(key.models)}.")
        if body.get("n", 1) != 1:
            raise GatewayError(400, "bad_request", "The gateway supports only n = 1.")
        asked = body.get("max_tokens") or body.get("max_completion_tokens") or self.default_max_tokens
        if not isinstance(asked, int) or asked < 1:
            raise GatewayError(400, "bad_request", "max_tokens must be a positive whole number.")
        ready = {k: v for k, v in body.items() if k != "max_completion_tokens"}
        ready["max_tokens"] = min(asked, self.highest_max_tokens)
        ready["stream"] = bool(body.get("stream"))
        if ready["stream"]:
            ready["stream_options"] = {"include_usage": True}  # the limits need the real numbers
        return ready

    def reserve(self, key, body):
        """Take one request and the highest possible number of tokens from the limits of the key."""
        need = estimate_prompt_tokens(body) + body["max_tokens"]
        if need > key.tokens.size:
            raise GatewayError(400, "too_large", f"This request may use {need} tokens. Your limit is {key.tokens.size} for one minute. Send a smaller prompt or max_tokens.")
        wait = key.requests.take(1)
        if wait:
            raise GatewayError(429, "too_many_requests", f"Too many requests. Try again in {math.ceil(wait)} s.", wait)
        wait = key.tokens.take(need)
        if wait:
            key.requests.give_back(1)
            raise GatewayError(429, "too_many_tokens", f"Token limit reached. Try again in {math.ceil(wait)} s.", wait)
        return need

    # ----- Asking the model servers -----

    async def ask(self, target, body, traceparent):
        """Ask one server. Returns when its answer has begun, or raises UpstreamFailed or Refused."""
        upstream = self.upstreams[target["upstream"]]
        if upstream.active >= upstream.max_active:
            raise UpstreamFailed("full")
        upstream.active += 1
        response = None
        try:
            async with asyncio.timeout(self.first_token_timeout if body["stream"] else self.answer_timeout):
                request = self.client.build_request("POST", upstream.url + "/chat/completions",
                                                    json={**body, "model": target["model"]}, headers=upstream.headers(traceparent))
                response = await self.client.send(request, stream=True)
                if response.status_code in (400, 413, 422):
                    raise Refused(response.status_code, await response.aread())
                if response.status_code != 200:
                    raise UpstreamFailed(f"HTTP {response.status_code}")
                opened = Opened(upstream, response)
                if not body["stream"]:
                    await response.aread()
                    opened.usage = response.json().get("usage")
                    upstream.fails = 0
                    return opened
                opened.events = sse_events(response)
                async for event in opened.events:
                    opened.held.append(event)
                    data = data_of(event)
                    if data.get("error"):
                        raise UpstreamFailed("error before the first token")
                    if has_token(data):
                        upstream.fails = 0
                        return opened
                raise UpstreamFailed("ended before the first token")
        except BaseException as error:  # also when the client went away
            upstream.active -= 1
            if response is not None:
                await response.aclose()
            if isinstance(error, (httpx.HTTPError, TimeoutError, ValueError)):
                error = UpstreamFailed(type(error).__name__)
            if isinstance(error, UpstreamFailed) and str(error) != "HTTP 429":
                upstream.fails += 1
            raise error

    async def first_answer(self, body, record):
        """Ask the servers of this model, one after another, until one of them begins to answer."""
        targets = self.models[body["model"]]
        # Servers that failed go to the end of the list. They still get a chance if nobody else can answer.
        for target in sorted(targets, key=lambda t: not self.upstreams[t["upstream"]].healthy):
            step = {"upstream": target["upstream"], "model": target["model"], "start": time.monotonic() - record.started, "error": ""}
            record.steps.append(step)
            try:
                opened = await self.ask(target, body, record.traceparent)
                record.upstream = target["upstream"]
                return opened
            except (UpstreamFailed, Refused) as error:
                step["error"] = str(error)
                if isinstance(error, Refused):
                    raise
            except BaseException as error:
                step["error"] = type(error).__name__
                raise
            finally:
                step["end"] = time.monotonic() - record.started
        if any(step["error"] in ("full", "HTTP 429") for step in record.steps):
            raise GatewayError(503, "overloaded", "All model servers are busy. Try again soon.", 5)
        raise GatewayError(502, "no_server", "No model server could answer.")

    async def relay(self, opened, record, wants_usage):
        """Pass the events on. From here on there is no fallback: the client already has a part of the answer."""
        record.error = "client went away"  # stays, unless one of the other two endings happens
        try:
            for event in opened.held:
                record.completion_tokens += has_token(data_of(event))
                yield event + "\n\n"
            done = False
            while not done:
                async with asyncio.timeout(self.gap_timeout):
                    event = await anext(opened.events)
                data = data_of(event)
                done = event.strip() == "data: [DONE]"
                if data.get("usage"):
                    record.prompt_tokens, record.completion_tokens = data["usage"]["prompt_tokens"], data["usage"]["completion_tokens"]
                    record.counted = True
                    if not data.get("choices") and not wants_usage:
                        continue  # the client did not ask for this event
                if not record.counted:
                    record.completion_tokens += has_token(data)
                if done:
                    record.error = ""  # before the yield: many clients close the connection at [DONE]
                yield event + "\n\n"
        except (httpx.HTTPError, TimeoutError, StopAsyncIteration, ValueError) as error:
            opened.upstream.fails += 1
            record.error = f"broken after the first token: {type(error).__name__}"
            message = {"error": {"message": "The model server stopped in the middle of the answer.", "type": "gateway_error", "code": "broken_stream"}}
            yield f"data: {json.dumps(message)}\n\n"  # and no [DONE]

    async def watch_health(self):
        async def check(upstream):
            try:
                answer = await self.client.get(upstream.url + "/models", headers=upstream.headers(), timeout=5)
                upstream.fails = 0 if answer.status_code == 200 else upstream.fails + 1
            except httpx.HTTPError:
                upstream.fails += 1

        while True:
            await asyncio.gather(*(check(u) for u in self.upstreams.values()))
            await asyncio.sleep(self.health_every)


class Relay(StreamingResponse):
    """Cleans up in every case, also if the client leaves before the first piece was sent."""

    def __init__(self, events, clean_up, headers):
        super().__init__(events, media_type="text/event-stream", headers=headers)
        self.clean_up = clean_up

    async def __call__(self, scope, receive, send):
        try:
            await super().__call__(scope, receive, send)
        finally:
            await self.clean_up()


async def client_gone(request):
    while (await request.receive())["type"] != "http.disconnect":
        pass


def create_app(config, observers=()):
    @contextlib.asynccontextmanager
    async def lifespan(app):
        async with httpx.AsyncClient(timeout=httpx.Timeout(None, connect=3), limits=httpx.Limits(max_connections=None)) as client:
            app.state.gateway.client = client
            watcher = asyncio.create_task(app.state.gateway.watch_health())
            yield
            watcher.cancel()

    app = FastAPI(lifespan=lifespan, docs_url=None, redoc_url=None, openapi_url=None)
    app.state.gateway = gateway = Gateway(config, None, observers)

    @app.get("/health")
    async def health():
        return {"status": "ok"}

    @app.get("/ready")
    async def ready():
        healthy = [u.name for u in gateway.upstreams.values() if u.healthy]
        return JSONResponse({"healthy": healthy}, 200 if healthy else 503)

    @app.get("/v1/models")
    async def models(request: Request):
        try:
            key = find_key(gateway.keys, request.headers.get("authorization"))
        except GatewayError as error:
            return error.response()
        return {"object": "list", "data": [{"id": alias, "object": "model", "owned_by": "gateway"} for alias in key.models]}

    @app.post("/v1/chat/completions")
    async def chat(request: Request):
        traceparent = request.headers.get("traceparent", "")
        record = Record(id=uuid.uuid4().hex[:16], traceparent=traceparent if traceparent.isascii() else "")
        key, reserved = None, 0

        def finish():
            record.seconds = time.monotonic() - record.started
            if key and reserved:
                key.tokens.give_back(reserved - record.prompt_tokens - record.completion_tokens)
            log.info(json.dumps({k: v for k, v in vars(record).items() if k not in ("started", "traceparent")}))
            for observer in observers:
                observer(record)

        def answer_with(error):
            record.status, record.error = error.status, error.code
            finish()
            response = error.response()
            response.headers["x-request-id"] = record.id
            return response

        try:
            key = find_key(gateway.keys, request.headers.get("authorization"))
            record.key = key.name
            raw = b""
            async for part in request.stream():
                raw += part
                if len(raw) > MAX_BODY:
                    raise GatewayError(413, "too_large", f"The body is larger than {MAX_BODY} bytes.")
            try:
                sent = json.loads(raw)
                # NaN and broken characters cannot be sent on. Found later, they would look like a broken server.
                json.dumps(sent, ensure_ascii=False, allow_nan=False).encode()
            except (ValueError, RecursionError):
                raise GatewayError(400, "bad_request", "The body is not valid JSON.") from None
            body = gateway.prepare(key, sent)
            record.model, record.stream = body["model"], body["stream"]
            reserved = gateway.reserve(key, body)
        except GatewayError as error:
            return answer_with(error)

        # Wait for the first token, but stop at once if the client goes away.
        work = asyncio.create_task(gateway.first_answer(body, record))
        gone = asyncio.create_task(client_gone(request))
        try:
            await asyncio.wait({work, gone}, return_when=asyncio.FIRST_COMPLETED)
        finally:
            gone.cancel()
            if not work.done():
                work.cancel()
        try:
            opened = await work
        except GatewayError as error:
            return answer_with(error)
        except Refused as error:
            record.status, record.error = error.status, "refused by the model server"
            finish()
            return Response(error.content, error.status, {"x-request-id": record.id}, "application/json")
        except asyncio.CancelledError:
            return answer_with(GatewayError(499, "client_gone", "The client closed the connection."))

        record.status, record.first_token = 200, time.monotonic() - record.started
        record.prompt_tokens = estimate_prompt_tokens(body)
        headers = {"x-request-id": record.id, "x-upstream": record.upstream}

        async def clean_up():
            opened.upstream.active -= 1
            finish()
            await opened.response.aclose()  # if the answer is not complete, this tells the model server to stop

        if body["stream"]:
            wants_usage = bool((sent.get("stream_options") or {}).get("include_usage"))
            return Relay(gateway.relay(opened, record, wants_usage), clean_up, headers)
        usage = opened.usage or {}
        if usage:
            record.prompt_tokens, record.completion_tokens, record.counted = usage["prompt_tokens"], usage["completion_tokens"], True
        record.first_token = None  # without streaming nobody sees a first token
        await clean_up()
        return Response(opened.response.content, 200, headers, "application/json")

    return app


def load(path):
    with open(path, "rb") as file:
        return tomllib.load(file)


if __name__ == "__main__":
    import uvicorn

    parser = argparse.ArgumentParser()
    parser.add_argument("config")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=9000)
    arguments = parser.parse_args()
    logging.basicConfig(level=logging.INFO, format="%(message)s")
    logging.getLogger("httpx").setLevel(logging.WARNING)
    uvicorn.run(create_app(load(arguments.config)), host=arguments.host, port=arguments.port, log_level="warning")
