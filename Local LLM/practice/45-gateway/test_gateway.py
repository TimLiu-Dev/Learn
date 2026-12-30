"""Tests for the gateway, with real HTTP servers on this machine and no model.

    python -m pytest -q practice/45-gateway                  # your gateway.py
    SOLUTION=1 python -m pytest -q practice/45-gateway       # the solution
"""
import contextlib
import json
import os
import socket
import sys
import threading
import time
from pathlib import Path

import httpx
import pytest
import uvicorn

here = Path(__file__).parent
sys.path[:0] = [str(here / "solution" if os.environ.get("SOLUTION") else here), str(here)]
import gateway as gw  # noqa: E402
from fake_upstream import create_fake  # noqa: E402

KEY, OTHER = "sk-test-key", "sk-other-key"
ASK = {"model": "main", "messages": [{"role": "user", "content": "hello"}], "max_tokens": 50}


@contextlib.contextmanager
def serve(app):
    """Run an app on a free port, in a thread."""
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        port = s.getsockname()[1]
    server = uvicorn.Server(uvicorn.Config(app, port=port, log_level="critical", timeout_graceful_shutdown=1))
    thread = threading.Thread(target=server.run, daemon=True)
    thread.start()
    while not server.started:
        time.sleep(0.01)
    yield f"http://127.0.0.1:{port}"
    server.should_exit = True
    thread.join(5)


def until(condition, seconds=3):
    end = time.monotonic() + seconds
    while not condition() and time.monotonic() < end:
        time.sleep(0.02)
    return condition()


class World:
    """Two fake model servers, called a and b, and one gateway."""

    def __init__(self, a, b, app, url, records):
        self.a, self.b, self.app, self.url, self.records = a, b, app, url, records
        self.upstreams = app.state.gateway.upstreams

    def post(self, key=KEY, **changes):
        return httpx.post(self.url + "/v1/chat/completions", json={**ASK, **changes}, headers={"Authorization": f"Bearer {key}"}, timeout=10)

    def stream(self, key=KEY, **changes):
        """Returns the response, the text and the raw events."""
        response = self.post(key, stream=True, **changes)
        events = [line[6:] for line in response.text.split("\n") if line.startswith("data: ")]
        pieces = [json.loads(e) for e in events if e != "[DONE]"]
        text = "".join(c["delta"].get("content") or "" for p in pieces for c in p.get("choices", []))
        return response, text, events


@pytest.fixture
def world(request):
    options = getattr(request, "param", {})
    fake_a, fake_b, records = create_fake("a"), create_fake("b"), []
    with serve(fake_a) as url_a, serve(fake_b) as url_b:
        os.environ["TEST_UPSTREAM_KEY"] = "upstream-secret"
        config = {
            "gateway": {"first_token_timeout": 0.5, "gap_timeout": 0.5, "answer_timeout": 0.5, "health_every": 60, **options.get("gateway", {})},
            "upstreams": {"a": {"url": url_a + "/v1", "key_env": "TEST_UPSTREAM_KEY", "max_active": 1}, "b": {"url": url_b + "/v1", "max_active": 1}},
            "models": {"main": {"targets": [{"upstream": "a", "model": "real-a"}, {"upstream": "b", "model": "real-b"}]},
                       "secret": {"targets": [{"upstream": "a", "model": "real-a"}]}},
            "keys": {"tester": {"sha256": gw.hash_key(KEY), "models": ["main"], "requests_per_minute": 100, "tokens_per_minute": 1000, **options.get("key", {})},
                     "other": {"sha256": gw.hash_key(OTHER), "models": ["main"], "requests_per_minute": 100, "tokens_per_minute": 1000}},
        }
        app = gw.create_app(config, observers=[records.append])
        with serve(app) as url:
            yield World(fake_a.state, fake_b.state, app, url, records)


# ---------- Keys, models and limits ----------

def test_key_is_needed(world):
    assert world.post(key="wrong").status_code == 401
    assert httpx.post(world.url + "/v1/chat/completions", json=ASK).status_code == 401
    assert httpx.get(world.url + "/v1/models").status_code == 401
    assert world.a.seen["requests"] == 0, "a request without a key must not reach a model server"


def test_client_key_stays_in_the_gateway(world):
    assert world.post().status_code == 200
    assert world.a.seen["last_auth"] == "Bearer upstream-secret"


def test_alias_becomes_the_real_name(world):
    world.post()
    assert world.a.seen["last_body"]["model"] == "real-a"


def test_a_key_sees_only_its_models(world):
    listed = httpx.get(world.url + "/v1/models", headers={"Authorization": f"Bearer {KEY}"}).json()
    assert [m["id"] for m in listed["data"]] == ["main"]
    assert world.post(model="secret").status_code == 404


def test_unknown_fields_are_refused(world):
    answer = world.post(chat_template="{{ evil }}")
    assert answer.status_code == 400 and "chat_template" in answer.text
    for broken in (b'{"temperature": NaN}', b'{"messages": "\\ud800"}'):
        answer = httpx.post(world.url + "/v1/chat/completions", content=broken, headers={"Authorization": f"Bearer {KEY}"})
        assert "not valid JSON" in answer.text


@pytest.mark.parametrize("world", [{"key": {"requests_per_minute": 2}}], indirect=True)
def test_request_limit_for_each_key(world):
    assert [world.post().status_code for _ in range(3)] == [200, 200, 429]
    assert int(world.post().headers["retry-after"]) >= 1
    assert gw.GatewayError(429, "", "", 2.4).response().headers["retry-after"] == "3", "after 2 seconds the client would be refused again"
    assert world.post(key=OTHER).status_code == 200, "the limit of one key must not touch another key"


def test_unused_tokens_come_back(world):
    # Each request reserves about 900 of 1,000 tokens and uses 15. Without the refund the second one fails.
    assert [world.post(max_tokens=900).status_code for _ in range(3)] == [200, 200, 200]


def test_request_above_the_limit(world):
    assert world.post(max_tokens=5000).status_code == 400, "waiting cannot help here, so 429 would be wrong"


def test_bucket_fills_up_again():
    now = [0.0]
    bucket = gw.Bucket(60, clock=lambda: now[0])
    assert bucket.take(60) == 0
    assert bucket.take(10) == pytest.approx(10)
    now[0] = 10
    assert bucket.take(10) == 0


# ---------- Streaming ----------

def test_stream_arrives_piece_by_piece(world):
    world.a.fake["gap"] = 0.1
    times = []
    with httpx.stream("POST", world.url + "/v1/chat/completions", json={**ASK, "stream": True}, headers={"Authorization": f"Bearer {KEY}"}) as response:
        for line in response.iter_lines():
            if '"content": "a' in line:
                times.append(time.monotonic())
    assert len(times) == 5 and times[-1] - times[0] > 0.3, "the gateway must not collect the answer first"


def test_usage_is_counted_but_not_shown(world):
    _, text, events = world.stream()
    assert text == "a0 a1 a2 a3 a4 " and events[-1] == "[DONE]"
    assert not any('"usage"' in e for e in events), "the client did not ask for usage"
    until(lambda: world.records)
    record = world.records[-1]
    assert (record.prompt_tokens, record.completion_tokens, record.counted) == (10, 5, True)
    assert any('"usage"' in e for e in world.stream(stream_options={"include_usage": True})[2])


# ---------- Fallback ----------

@pytest.mark.parametrize("mode", ["error", "busy", "die_early", "hang"])
def test_fallback_before_the_first_token(world, mode):
    world.a.fake["mode"] = mode
    response, text, events = world.stream()
    assert response.status_code == 200 and response.headers["x-upstream"] == "b"
    assert text == "b0 b1 b2 b3 b4 " and events[-1] == "[DONE]"
    assert world.a.seen["requests"] == 1, "server a is first in the list, so it gets the first chance"


@pytest.mark.parametrize("mode", ["die_late", "stall"])
def test_no_fallback_after_the_first_token(world, mode):
    world.a.fake["mode"] = mode
    _, text, events = world.stream()
    assert text == "a0 a1 a2 ", "never mix two answers"
    assert "error" in json.loads(events[-1]), "the client must see that the answer is not complete"
    assert world.b.seen["requests"] == 0


def test_a_wrong_request_is_not_repeated(world):
    world.a.fake["mode"] = "refuse"
    answer = world.post()
    assert answer.status_code == 400 and "a says refuse" in answer.text
    assert world.b.seen["requests"] == 0


@pytest.mark.parametrize("world", [{"gateway": {"health_every": 0.1}}], indirect=True)
def test_all_servers_down(world):
    world.a.fake["mode"] = world.b.fake["mode"] = "error"
    assert world.post().status_code == 502
    assert until(lambda: httpx.get(world.url + "/ready").status_code == 503)
    assert httpx.get(world.url + "/health").status_code == 200, "the gateway itself still lives"


@pytest.mark.parametrize("world", [{"gateway": {"health_every": 0.1}}], indirect=True)
def test_unhealthy_server_is_asked_last(world):
    world.a.fake["mode"] = "error"
    assert until(lambda: not world.upstreams["a"].healthy)
    before = world.a.seen["requests"]
    assert world.post().headers["x-upstream"] == "b"
    assert world.a.seen["requests"] == before
    world.a.fake["mode"] = "ok"
    assert until(lambda: world.upstreams["a"].healthy)
    assert world.post().headers["x-upstream"] == "a"


def test_one_server_broken_and_the_other_one_full(world):
    world.a.fake["mode"] = "error"
    world.b.fake["mode"] = "busy"
    answer = world.post()
    assert answer.status_code == 503 and "retry-after" in answer.headers, "one server only needs time, so the client may try again"


def test_full_servers(world):
    world.a.fake["gap"] = world.b.fake["gap"] = 0.15
    answers = []
    threads = [threading.Thread(target=lambda: answers.append(world.post(stream=True))) for _ in range(3)]
    for t in threads:
        t.start()
        time.sleep(0.05)
    for t in threads:
        t.join()
    assert sorted(a.status_code for a in answers) == [200, 200, 503]
    assert {a.headers.get("x-upstream") for a in answers} == {"a", "b", None}
    assert all(u.active == 0 for u in world.upstreams.values())


# ---------- Cancellation ----------

@pytest.mark.parametrize("moment", ["before the first token", "after the first token"])
def test_client_leaves(world, moment):
    world.a.fake.update(first=0.3 if moment.startswith("before") else 0, gap=0.1, tokens=30)
    with contextlib.suppress(httpx.TimeoutException):
        with httpx.stream("POST", world.url + "/v1/chat/completions", json={**ASK, "stream": True}, headers={"Authorization": f"Bearer {KEY}"}, timeout=0.15) as response:
            for _ in response.iter_lines():
                break
    assert until(lambda: world.a.seen["cancelled"] == 1, 1), "the model server must stop writing"
    assert until(lambda: world.upstreams["a"].active == 0)
    assert world.b.seen["requests"] == 0, "a client that left needs no second server"
    assert world.records[-1].error in ("client_gone", "client went away")
